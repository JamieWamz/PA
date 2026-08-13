# Local model asset

Place one compatible LiteRT-LM `.litertlm` model in this directory and name it
`pa-manager.litertlm`. Model binaries are deliberately ignored by Git because a
quantized 1–2B model is typically 0.5–1.5 GB and its redistribution license
must be accepted by the device owner.

The app never downloads a model. It copies the bundled asset into private app
storage on first use because LiteRT-LM requires a filesystem path.
