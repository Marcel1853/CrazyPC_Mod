# Mikrofon-Block mit künstlicher Stimme prüfen: stimmtest.sh NAME LAUTSTÄRKE ORDNER (darin stimme.wav, ein 440-Hz-Ton, 20 s)
# Vorher: Voice-Mod nach run/mods, in run/config/voicechat/voicechat-client.properties onboarding_finished=true, muted=false,
# voice_activity_detection=false und denoiser=false, dann zwei stumme Geräte anlegen:
#   pactl load-module module-null-sink sink_name=crazymic   (ebenso crazystumm; danach mit unload-module wieder entfernen)
# und das Spiel starten mit ALSOFT_DRIVERS=pulse PULSE_SOURCE=crazymic.monitor PULSE_SINK=crazystumm ./gradlew runClient
# Erwartet: bei „still“ Pegel 0, bei „laut“ deutlich 440 Hz.
S=$3; G="python3 $(dirname "$0")/spiel.py"; n=$1
$G cmd "/gamemode creative" "/tp @s 3000.5 100 3000.5 0 12" >/dev/null; sleep 2
$G cmd "/fill 2990 99 2990 3010 99 3010 stone" "/fill 2990 100 2990 3010 104 3010 air" "/setblock 3000 100 3003 crazypc:creative_computer[facing=north]{On:1b}" "/setblock 3001 100 3003 crazypc:speaker[facing=north]" "/setblock 3000 100 3002 crazypc:microphone[facing=north]{Switches:7,Volume:$2}" "/tp @s 3000.5 100 3000.8 0 40" | tail -3
sleep 5; $G cmd "/data get block 3000 100 3003 On" | tail -1
rec() { timeout 3 parecord -d crazystumm.monitor --file-format=wav $1; }
rec $S/still_$n.wav
paplay -d crazymic $S/stimme.wav & sleep 2; rec $S/laut_$n.wav; $G use; sleep 1.5; $G shot $S/v_$n.png; $G key Escape; wait
python3 - $S/still_$n.wav $S/laut_$n.wav <<'P'
import sys,wave,array,math
for f in sys.argv[1:]:
    w=wave.open(f); a=array.array("h",w.readframes(w.getnframes())); ch=w.getnchannels(); r=w.getframerate(); m=a[::ch][r//2:]
    def pw(hz):
        c=sum(x*math.cos(2*math.pi*hz*i/r) for i,x in enumerate(m)); s=sum(x*math.sin(2*math.pi*hz*i/r) for i,x in enumerate(m)); return 2*math.hypot(c,s)/max(1,len(m))
    print(f[-12:],"Pegel",round(math.sqrt(sum(x*x for x in m)/max(1,len(m)))),"440 Hz",round(pw(440)),"bei",round(len(m)/r,1),"s")
P
