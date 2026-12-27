# Pegelanzeige am Telefon mit künstlicher Stimme prüfen: telefontest.sh NAME ORDNER (darin stimme.wav)
# Vorbereitung wie in stimmtest.sh. Ein Spieler reicht: Er ruft das Telefon daneben an und nimmt selbst ab, beide Balken zeigen dann seine Stimme.
# Erwartet: pegel_NAME_still.png ohne Ausschlag, pegel_NAME_laut.png mit Ausschlag auf beiden Seiten.
n=$1; S=$2; G="python3 $(dirname "$0")/spiel.py"
$G cmd "/gamemode creative" "/tp @s 3000.5 100 3100.5 0 12" >/dev/null; sleep 2
$G cmd "/fill 2990 99 3090 3010 99 3110 stone" "/fill 2990 100 3090 3010 104 3110 air" "/setblock 3000 100 3103 crazypc:creative_computer[facing=north]{On:1b}" \
  "/setblock 2999 100 3103 crazypc:phone[facing=north]" "/setblock 3001 100 3103 crazypc:phone[facing=north]" >/dev/null
sleep 6
nr=$($G cmd "/data get block 3001 100 3103 Number" | tail -1 | grep -oE "[0-9]+$"); echo "Nummer: $nr"
look() { $G cmd "/tp @s $1 100 3101.2 0 32" >/dev/null; sleep 1; }
look 2999.5; $G use; sleep 1.5; $G key $(echo $nr | grep -o .) Return; sleep 1.5; $G shot $S/pegel_${n}_ruf.png; $G key Escape; sleep .5
look 3001.5; $G use; sleep 1.5; $G key Return; sleep 2; $G shot $S/pegel_${n}_still.png
paplay -d crazymic $S/stimme.wav & sleep 2; $G shot $S/pegel_${n}_laut.png; wait; sleep 1.5; $G shot $S/pegel_${n}_danach.png
$G key Escape
