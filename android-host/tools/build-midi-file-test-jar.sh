#!/usr/bin/env bash
set -euo pipefail

ANDROID_HOST="$(cd "$(dirname "$0")/.." && pwd)"
REPOSITORY_ROOT="$(cd "$ANDROID_HOST/.." && pwd)"
SAMPLE="$ANDROID_HOST/sample"
ENGINE_JAR="$ANDROID_HOST/app/src/main/assets/engine.jar"
MIDI_FILE="${1:?Usage: bash build-midi-file-test-jar.sh <midi-file> [output-jar]}"
OUTPUT_JAR="${2:-$REPOSITORY_ROOT/generated-artifacts/v2-sonivox-midi-file-test.jar}"
BUILD="$ANDROID_HOST/build/midi-file-test"
CLASSES="$BUILD/classes"
STAGE="$BUILD/stage"

if [[ ! -f "$MIDI_FILE" ]]; then
    echo "MIDI file not found: $MIDI_FILE" >&2
    exit 1
fi
if [[ ! -f "$ENGINE_JAR" ]]; then
    echo "Build the J2MEX engine first: $ENGINE_JAR" >&2
    exit 1
fi

rm -rf "$BUILD"
mkdir -p "$CLASSES" "$STAGE" "$(dirname "$OUTPUT_JAR")"
javac --release 8 -encoding UTF-8 -cp "$ENGINE_JAR" \
    -d "$CLASSES" "$SAMPLE/MidiFileTestMIDlet.java"

cp "$CLASSES"/MidiFileTestMIDlet*.class "$STAGE"/
cp "$MIDI_FILE" "$STAGE/title.mid"
jar cfm "$OUTPUT_JAR" "$SAMPLE/MIDI-FILE-TEST.MF" -C "$STAGE" .
echo "Created $OUTPUT_JAR"
