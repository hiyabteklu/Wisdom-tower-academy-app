# TTS step 1: voice publishing workflow (owner must add it by hand)

The assistant cannot write to `.github/workflows/`. Create `.github/workflows/publish-voices.yml`,
paste the block below, commit, then run Actions > **Publish lecture voices** with the defaults.
Not run or tested yet.

Decision: self-hosted downloads, no Play Store. Engine and voice download together on one tap.
The app stays small; the phone voice is the default and the fallback.

Next (step 2): download manager reading
`https://github.com/hiyabteklu/Wisdom-tower-academy-app/releases/download/voices-v1/voices.json`,
verifying sha256, unpacking to app-private storage, `System.load` of onnxruntime then sherpa-onnx-jni.
The Kotlin API must match the engine version (1.13.8). Version 2.x dropped built-in espeak-ng.
Before release: check both voice licences and espeak-ng data (GPL-3.0).

```yaml
name: Publish lecture voices
on:
  workflow_dispatch:
    inputs:
      sherpa:
        description: "sherpa-onnx version (1.x)"
        required: true
        default: "1.13.8"
      tag:
        description: "Release tag"
        required: true
        default: "voices-v1"
permissions:
  contents: write
jobs:
  publish:
    runs-on: ubuntu-latest
    env:
      SHERPA: ${{ inputs.sherpa }}
      TAG: ${{ inputs.tag }}
      GH_TOKEN: ${{ github.token }}
    steps:
      - name: Download engine and voices
        run: |
          set -euo pipefail
          base=https://github.com/k2-fsa/sherpa-onnx/releases/download
          curl -fL --retry 3 -o engine.tar.bz2 "$base/v$SHERPA/sherpa-onnx-v$SHERPA-android.tar.bz2"
          mkdir engine && tar xjf engine.tar.bz2 -C engine
          for v in vits-piper-en_US-amy-low vits-piper-en_US-libritts_r-medium; do
            curl -fL --retry 3 -o "$v.tar.bz2" "$base/tts-models/$v.tar.bz2"
            tar xjf "$v.tar.bz2"
          done
      - name: Zip and write voices.json
        run: |
          cat > pack.py <<'PY'
          import hashlib, json, os, zipfile
          from pathlib import Path

          repo, tag = os.environ["GITHUB_REPOSITORY"], os.environ["TAG"]
          Path("out").mkdir()

          def pack(name, files):
              path = Path("out") / name
              with zipfile.ZipFile(path, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
                  for src, arc in files:
                      z.write(src, arc)
              return {
                  "url": f"https://github.com/{repo}/releases/download/{tag}/{name}",
                  "sizeBytes": path.stat().st_size,
                  "installedBytes": sum(Path(s).stat().st_size for s, _ in files),
                  "sha256": hashlib.sha256(path.read_bytes()).hexdigest(),
              }

          engines = {}
          for abi in ("arm64-v8a", "armeabi-v7a"):
              libs = []
              for lib in ("libonnxruntime.so", "libsherpa-onnx-jni.so"):
                  found = [p for p in Path("engine").rglob(lib) if p.parent.name == abi]
                  if len(found) != 1:
                      raise SystemExit(f"{lib} for {abi}: found {len(found)}")
                  libs.append((found[0], lib))
              engines[abi] = pack(f"engine-{abi}.zip", libs)

          voices = []
          for folder, vid, name, desc, ram in (
              ("vits-piper-en_US-amy-low", "amy", "Amy", "Clear female English voice. Lighter download.", 2000),
              ("vits-piper-en_US-libritts_r-medium", "libri", "Libri", "Fuller, smoother English voice. Larger download.", 3000),
          ):
              root = Path(folder)
              files = [(p, p.relative_to(root).as_posix()) for p in sorted(root.rglob("*")) if p.is_file()]
              entry = {"id": vid, "name": name, "description": desc, "engine": "sherpa-vits", "minRamMb": ram}
              entry.update(pack(f"voice-{vid}.zip", files))
              voices.append(entry)

          manifest = {"sherpaVersion": os.environ["SHERPA"], "engines": engines, "voices": voices}
          Path("out/voices.json").write_text(json.dumps(manifest, indent=2))
          print(json.dumps(manifest, indent=2))
          PY
          python3 pack.py
      - name: Publish release
        run: |
          gh release create "$TAG" out/* --repo "$GITHUB_REPOSITORY" --latest=false \
            --title "Lecture voices ($TAG)" \
            --notes "Downloadable lecture voice files. Engine: sherpa-onnx $SHERPA (Apache-2.0), ONNX Runtime (MIT). Voice licences are in each voice zip. espeak-ng data is GPL-3.0."
```
