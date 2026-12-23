"""Blender-Skript (headless): wandelt alle WAV-Dateien eines Ordners in Mono-Ogg-Vorbis um.
Aufruf: blender -b --factory-startup -P to_ogg.py -- <wav_ordner> <ogg_ordner>"""
import bpy, os, sys

args = sys.argv[sys.argv.index("--") + 1:]
src, dst = args
os.makedirs(dst, exist_ok=True)
scene = bpy.context.scene
scene.render.fps = 100
scene.render.ffmpeg.audio_channels = "MONO"
scene.render.ffmpeg.audio_mixrate = 44100
if scene.sequence_editor is None:
    scene.sequence_editor_create()
seq = scene.sequence_editor
strips = seq.strips if hasattr(seq, "strips") else seq.sequences

for name in sorted(os.listdir(src)):
    if not name.endswith(".wav"):
        continue
    for s in list(strips):
        strips.remove(s)
    strip = strips.new_sound(name, os.path.join(src, name), channel=1, frame_start=1)
    scene.frame_start = 1
    scene.frame_end = max(1, int(strip.frame_final_end) - 1)
    out = os.path.join(dst, name[:-4] + ".ogg")
    bpy.ops.sound.mixdown(filepath=out, check_existing=False, container="OGG", codec="VORBIS", channels="MONO",
                          format="F32", mixrate=44100, bitrate=128)
    print("OGG:", out, os.path.getsize(out))
