# Complete importer regression

The original fixture XML in `fixture/` is dedicated to the public domain under
CC0-1.0. The runner packages those OPC parts as a deterministic DOCX containing
normal OMML text with bold run properties, adjacent normal runs, style controls,
prose and a table. Existing JVM tests separately retain normal-over-bold MathML
scope checks and all four whitespace modes.

The baseline owner selected this checked-in normal-override fixture as the agreed
input and designated an independently frozen complete importer image as its
reference. The exact image identity and invocation receipts are retained in
private execution evidence. Wider private corpus acceptance stays with Scripello.

Run with Python 3.9+ and Docker, supplying the designated frozen reference and
compatible runtime images already available locally, and a fresh external
evidence directory:

```sh
python3 tests/full-importer/check.py \
  --reference-image "$REFERENCE_IMAGE_ID" \
  --runtime-image "$RUNTIME_IMAGE_ID" \
  --before 3b88471cf65c4555ece156a1aa2222287d57caa4 \
  --evidence "$IMPORTER_EVIDENCE_DIR"
```

Both image arguments require immutable `sha256:` image IDs. The reference must
contain the independent complete frozen importer graph that preserves explicit
normal. The runtime must support this repository's XProc 1.0 graph. Each image
provides `/opt/transpect/calabash/calabash.sh`, the complete external libraries
and catalog at `/opt/transpect`, and `/opt/transpect/config/convert-docx.xpl`.
That driver calls the supported `docx2hub:convert` entry point with `srcpaths=yes`,
`mathtype2mml=yes`, `create-svg=false`, `remove-biblioentry-paragraphs=no`, and
`debug=yes`; its result is the complete original Hub checkpoint. The default
`mml-space-handling=mspace` is used. No XSLT stage wrapper substitutes for XProc.

The reference runs its untouched graph. The other two executions mount the entire
source-owned importer graph at `/opt/transpect/docx2hub`: first the pre-fix commit,
then the current worktree. All three receive identical DOCX bytes at the same
container path. Containers run offline with read-only roots and bounded resources
and are removed after use. Source hashes are checked inside the mounted runtime;
the source manifests, HEAD revision, mount receipts, commands, logs and complete
`original.hub.xml` outputs remain in the fresh external evidence directory.

The independent oracle is the complete frozen pipeline's output for this public
input, not a candidate-generated expected file. The comparator checks the whole
parsed XML document: expanded element/attribute names and values, ordered nodes,
all text including whitespace, comments and processing instructions. Namespace
declaration spelling and serializer byte choices are outside the parsed content
and structure contract. No attributes, source paths, IDs or text are waived.
The check requires the pre-fix source to lose normal attributes and differ from
the reference, and the candidate to match the complete reference. It therefore
rejects both the original omission and unrelated content or structure changes.

This proves the complete importer checkpoint for this public synthetic DOCX.
The unchanged strict baseline DOCX-to-HTML corpus acceptance remains mandatory
in Scripello after owner landing, including evolved Hub, HTML and other required
checkpoints. This repository check does not establish that consumer acceptance.
