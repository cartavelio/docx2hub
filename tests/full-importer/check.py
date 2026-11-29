#!/usr/bin/env python3
import argparse
import hashlib
import io
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tarfile
import uuid
from xml.dom import Node, minidom
from zipfile import ZIP_DEFLATED, ZipFile, ZipInfo


ROOT = Path(__file__).resolve().parents[2]
HERE = Path(__file__).resolve().parent
MATHML = "http://www.w3.org/1998/Math/MathML"
SOURCE_DIRS = ("xpl", "xsl", "sch", "xmlcatalog")


def run(command, **kwargs):
    return subprocess.run(command, check=True, **kwargs)


def write_json(path, value):
    path.write_text(json.dumps(value, indent=2) + "\n", encoding="utf-8")


def source_files(source):
    return sorted(path for directory in SOURCE_DIRS
                  for path in (source / directory).rglob("*") if path.is_file())


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def package(destination):
    with ZipFile(destination, "w") as archive:
        for path in sorted((HERE / "fixture").rglob("*")):
            if path.is_file():
                entry = ZipInfo(path.relative_to(HERE / "fixture").as_posix(),
                                date_time=(2000, 1, 1, 0, 0, 0))
                entry.compress_type = ZIP_DEFLATED
                archive.writestr(entry, path.read_bytes())


def model(node):
    if node.nodeType == Node.ELEMENT_NODE:
        attributes = tuple(sorted(
            ((attribute.namespaceURI or "", attribute.localName), attribute.value)
            for attribute in node.attributes.values()
            if attribute.namespaceURI != "http://www.w3.org/2000/xmlns/"
        ))
        return (node.nodeType, node.namespaceURI, node.localName, attributes,
                tuple(model(child) for child in node.childNodes))
    if node.nodeType == Node.DOCUMENT_NODE:
        return (node.nodeType, tuple(model(child) for child in node.childNodes))
    if node.nodeType == Node.DOCUMENT_TYPE_NODE:
        return (node.nodeType, node.name, node.publicId, node.systemId,
                node.internalSubset)
    return (node.nodeType, node.nodeName, node.nodeValue)


def parse(path):
    return minidom.parse(str(path))


def assert_reference(document):
    normal = [node for node in document.getElementsByTagNameNS(MATHML, "mtext")
              if node.getAttribute("mathvariant") == "normal"]
    assert normal, "Frozen output must exercise explicit normal mtext"
    text = "".join(node.data for node in document.getElementsByTagNameNS(MATHML, "mtext")
                   for node in node.childNodes if node.nodeType == Node.TEXT_NODE)
    assert "Delta" in text and "Alpha" in text and "Beta" in text


def convert(image, arm, source=None):
    name = "docx2hub-mtext-" + uuid.uuid4().hex
    current = arm / "current"
    (current / "debug" / "status").mkdir(parents=True)
    package(current / "original.docx")
    command = [
        "docker", "run", "--name", name, "--network", "none", "--read-only",
        "--memory", "4g", "--cpus", "3", "--pids-limit", "512",
        "--tmpfs", "/tmp:rw,size=512m", "--user", f"{os.getuid()}:{os.getgid()}",
        "-e", "HOME=/tmp", "-e", "HEAP=3072m",
        "-v", f"{arm}:/evidence",
    ]
    if source is not None:
        command += ["-v", f"{source}:/opt/transpect/docx2hub:ro"]
    script = """
set -eu
cd /evidence/current
if test -f /evidence/source.sha256; then
    cd /opt/transpect/docx2hub
    sha256sum -c /evidence/source.sha256 > /evidence/mounted-source-check.txt
    cd /evidence/current
fi
exec bash /opt/transpect/calabash/calabash.sh \
    -o result=/evidence/current/original.hub.xml \
    -o reports=/evidence/current/docx-reports.xml \
    /opt/transpect/config/convert-docx.xpl \
    file=/evidence/current/original.docx \
    debug-dir=file:///evidence/current/debug
"""
    command += ["--entrypoint", "bash", image, "-c", script]
    if source is not None:
        manifest = "".join(f"{digest(path)}  {path.relative_to(source).as_posix()}\n"
                           for path in source_files(source))
        (arm / "source.sha256").write_text(manifest, encoding="utf-8")
    write_json(arm / "command.json", command)
    try:
        with (arm / "conversion.log").open("wb") as log:
            run(command, stdout=log, stderr=subprocess.STDOUT, timeout=600)
        metadata = run(["docker", "inspect", name, "--format",
                        "{{json .Mounts}}"], capture_output=True, text=True).stdout
        (arm / "mounts.json").write_text(metadata, encoding="utf-8")
    finally:
        run(["docker", "rm", "-f", name], stdout=subprocess.DEVNULL)
    return parse(current / "original.hub.xml")


def main():
    parser = argparse.ArgumentParser(description="Complete DOCX-to-Hub regression")
    parser.add_argument("--reference-image", required=True,
                        help="Independent frozen graph, local sha256 image ID")
    parser.add_argument("--runtime-image", required=True,
                        help="Supported Calabash graph/runtime, local sha256 image ID")
    parser.add_argument("--before", required=True, help="Pre-fix source commit")
    parser.add_argument("--evidence", type=Path, required=True,
                        help="Fresh output directory inside this worktree")
    args = parser.parse_args()
    for image in (args.reference_image, args.runtime_image):
        if not re.fullmatch(r"sha256:[0-9a-f]{64}", image):
            parser.error("Images must use immutable local sha256 IDs")
    evidence = args.evidence.resolve()
    if not evidence.is_relative_to(ROOT):
        parser.error("Evidence must stay inside this worktree")
    evidence.mkdir(parents=True, exist_ok=False)
    revision = run(["git", "rev-parse", "HEAD"], cwd=ROOT,
                   capture_output=True, text=True).stdout.strip()
    before = run(["git", "rev-parse", "--verify", args.before + "^{commit}"],
                 cwd=ROOT, capture_output=True, text=True).stdout.strip()
    write_json(evidence / "provenance.json", {
        "head": revision, "before": before,
        "reference_image": args.reference_image, "runtime_image": args.runtime_image,
        "candidate_sources": {str(path.relative_to(ROOT)): digest(path)
                              for path in source_files(ROOT)},
        "fixture_sources": {str(path.relative_to(HERE)): digest(path)
                            for path in sorted((HERE / "fixture").rglob("*"))
                            if path.is_file()},
    })
    before_source = evidence / "before-source"
    before_source.mkdir()
    archive = run(["git", "archive", before, *SOURCE_DIRS], cwd=ROOT,
                  capture_output=True).stdout
    with tarfile.open(fileobj=io.BytesIO(archive)) as files:
        for member in files:
            destination = before_source / member.name
            if member.isdir():
                destination.mkdir(parents=True, exist_ok=True)
            elif member.isfile():
                destination.parent.mkdir(parents=True, exist_ok=True)
                with files.extractfile(member) as source, destination.open("wb") as target:
                    shutil.copyfileobj(source, target)
            else:
                raise ValueError("Unsupported source archive member")
    for arm in ("reference", "before", "candidate"):
        (evidence / arm).mkdir()
    reference = convert(args.reference_image, evidence / "reference")
    assert_reference(reference)
    old = convert(args.runtime_image, evidence / "before", before_source)
    candidate = convert(args.runtime_image, evidence / "candidate", ROOT)
    assert model(old) != model(reference), "Pre-fix source did not reproduce the mismatch"
    assert model(candidate) == model(reference), "Complete candidate Hub differs from frozen reference"
    old_normal = len([node for node in old.getElementsByTagNameNS(MATHML, "mtext")
                      if node.getAttribute("mathvariant") == "normal"])
    reference_normal = len([node for node in reference.getElementsByTagNameNS(MATHML, "mtext")
                            if node.getAttribute("mathvariant") == "normal"])
    assert old_normal < reference_normal, "Pre-fix output did not reproduce lost normal attributes"
    inputs = [digest(evidence / arm / "current" / "original.docx")
              for arm in ("reference", "before", "candidate")]
    assert len(set(inputs)) == 1, "Arms used different DOCX inputs"
    write_json(evidence / "result.json", {
        "complete_candidate_matches_reference": True,
        "before_matches_reference": False,
        "reference_normal_mtext": reference_normal,
        "before_normal_mtext": old_normal,
        "input_sha256": inputs[0],
    })
    print(f"Complete Hub matches frozen reference; pre-fix mismatch reproduced. Evidence: {evidence}")


if __name__ == "__main__":
    main()
