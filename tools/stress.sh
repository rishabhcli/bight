#!/bin/bash
# Press random buttons through the PICO CLI and stop if the app dies. usage: stress.sh [presses]
P=io.github.rishabhcli.bight; first=$(adb shell pidof $P); L=(Overhand Eight Bowline Reef Hitch Quiz "Next step" "Tie it yourself" "Tie it yourself" Watch "Show knot" Back "Look from behind" "Front view" "Pull tight" Restart "Lower half" "Upper half"); hit=0
for i in $(seq 1 "${1:-150}"); do
  t="${L[RANDOM % ${#L[@]}]}"; r=$(pico-cli interact act --package $P --text "$t" --action click --format json --compact 2>&1 | grep -c '"SUCCESS"'); hit=$((hit + (r > 0)))
  [ "$(adb shell pidof $P)" = "$first" ] || { echo "died after press $i ($t)"; exit 1; }
done; echo "$i presses, $hit landed, same process $first"
