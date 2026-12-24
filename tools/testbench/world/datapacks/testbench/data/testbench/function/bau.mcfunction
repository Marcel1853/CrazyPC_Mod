# Testbench: vier Stationen am Welt-Spawn. Neu aufbauen: /function testbench:bau
kill @e[tag=testbench]
kill @e[type=item,x=294,y=-61,z=294,dx=45,dy=9,dz=21]
fill 294 -60 294 338 -52 314 air
fill 294 -61 294 338 -61 314 smooth_stone
summon text_display 301.5 -56.6 300.5 {Tags:["testbench"],billboard:"vertical",text:"1  Touch-Monitor",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1.6f,1.6f,1.6f]}}
setblock 301 -60 300 oak_sign[rotation=0]{front_text:{messages:["Knopf antippen", "Beide Spieler", "müssen dasselbe", "sehen"]}}
setblock 300 -61 300 crazypc:creative_energy
setblock 300 -60 300 crazypc:computer[facing=south]
fill 300 -59 300 302 -58 300 crazypc:advanced_expandable_monitor[facing=south]
data merge block 300 -60 300 {On:1b,ComputerId:4001,Energy:{energy:50000},Parts:[{id:"crazypc:cpu_3",count:1},{id:"crazypc:ram_2",count:1},{},{id:"crazypc:ssd",count:1,components:{"crazypc:drive_id":40001}},{id:"crazypc:fan",count:1},{id:"crazypc:fan",count:1},{id:"crazypc:gpu_2",count:1},{}]}
summon text_display 310 -56.6 300.5 {Tags:["testbench"],billboard:"vertical",text:"2  Fässer und Redstone",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1.6f,1.6f,1.6f]}}
setblock 306 -60 299 crazypc:conduit{Types:16384}
setblock 307 -60 299 crazypc:conduit{Types:16384}
setblock 308 -60 299 crazypc:conduit{Types:16384}
setblock 309 -60 299 crazypc:conduit{Types:16384}
setblock 310 -60 299 crazypc:conduit{Types:16384}
setblock 311 -60 299 crazypc:conduit{Types:16384}
setblock 312 -60 299 crazypc:conduit{Types:16384}
setblock 313 -60 299 crazypc:conduit{Types:16384}
setblock 314 -60 299 crazypc:conduit{Types:16384}
setblock 310 -60 301 barrel[facing=up]
setblock 310 -60 300 crazypc:adapter[facing=south]{NetId:1}
setblock 312 -60 301 barrel[facing=up]
setblock 312 -60 300 crazypc:adapter[facing=south]{NetId:2}
data merge block 310 -60 301 {Items:[{Slot:0b,id:"minecraft:diamond",count:64}]}
setblock 314 -60 301 redstone_lamp
setblock 314 -60 300 crazypc:adapter[facing=south]{NetId:3}
setblock 315 -60 300 smooth_stone
setblock 315 -59 300 lever[face=floor,facing=south]
setblock 307 -60 300 oak_sign[rotation=0]{front_text:{messages:["Diamanten", "schieben, Lampe", "schalten,", "Hebel umlegen"]}}
setblock 306 -61 300 crazypc:creative_energy
setblock 306 -60 300 crazypc:computer[facing=south]
fill 306 -59 300 308 -58 300 crazypc:advanced_expandable_monitor[facing=south]
data merge block 306 -60 300 {On:1b,ComputerId:4002,Energy:{energy:50000},Parts:[{id:"crazypc:cpu_3",count:1},{id:"crazypc:ram_2",count:1},{},{id:"crazypc:ssd",count:1,components:{"crazypc:drive_id":40002}},{id:"crazypc:fan",count:1},{id:"crazypc:fan",count:1},{id:"crazypc:gpu_2",count:1},{}]}
summon text_display 322.5 -56.6 300.5 {Tags:["testbench"],billboard:"vertical",text:"3  Zwei Computer, ein Netz",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1.6f,1.6f,1.6f]}}
setblock 318 -60 299 crazypc:conduit{Types:16384}
setblock 319 -60 299 crazypc:conduit{Types:16384}
setblock 320 -60 299 crazypc:conduit{Types:16384}
setblock 321 -60 299 crazypc:conduit{Types:16384}
setblock 322 -60 299 crazypc:network_switch[facing=south]
setblock 323 -60 299 crazypc:conduit{Types:32}
setblock 324 -60 299 crazypc:conduit{Types:32}
setblock 320 -60 300 crazypc:network_storage[facing=south]{Items:[{Slot:0b,id:"crazypc:ssd",count:1,components:{"crazypc:drive_id":40010}}]}
setblock 320 -61 300 crazypc:creative_energy
setblock 322 -61 299 crazypc:creative_energy
setblock 319 -60 300 oak_sign[rotation=0]{front_text:{messages:["Einer links,", "einer rechts:", "Grüße schicken", ""]}}
setblock 318 -61 300 crazypc:creative_energy
setblock 318 -60 300 crazypc:computer[facing=south]
fill 318 -59 300 320 -58 300 crazypc:advanced_expandable_monitor[facing=south]
data merge block 318 -60 300 {On:1b,ComputerId:4003,Energy:{energy:50000},Parts:[{id:"crazypc:cpu_3",count:1},{id:"crazypc:ram_2",count:1},{},{id:"crazypc:ssd",count:1,components:{"crazypc:drive_id":40003}},{id:"crazypc:fan",count:1},{id:"crazypc:fan",count:1},{id:"crazypc:gpu_2",count:1},{}]}
setblock 324 -61 300 crazypc:creative_energy
setblock 324 -60 300 crazypc:computer[facing=south]
fill 324 -59 300 326 -58 300 crazypc:advanced_expandable_monitor[facing=south]
data merge block 324 -60 300 {On:1b,ComputerId:4004,Energy:{energy:50000},Parts:[{id:"crazypc:cpu_3",count:1},{id:"crazypc:ram_2",count:1},{},{id:"crazypc:ssd",count:1,components:{"crazypc:drive_id":40004}},{id:"crazypc:fan",count:1},{id:"crazypc:fan",count:1},{id:"crazypc:gpu_2",count:1},{}]}
summon text_display 331.5 -56.6 300.5 {Tags:["testbench"],billboard:"vertical",text:"4  Klavier",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1.6f,1.6f,1.6f]}}
setblock 331 -60 300 crazypc:speaker[facing=south]
setblock 332 -60 300 oak_sign[rotation=0]{front_text:{messages:["Tasten antippen", "Hören es beide?", "", ""]}}
setblock 330 -61 300 crazypc:creative_energy
setblock 330 -60 300 crazypc:computer[facing=south]
fill 330 -59 300 332 -58 300 crazypc:advanced_expandable_monitor[facing=south]
data merge block 330 -60 300 {On:1b,ComputerId:4005,Energy:{energy:50000},Parts:[{id:"crazypc:cpu_3",count:1},{id:"crazypc:ram_2",count:1},{},{id:"crazypc:ssd",count:1,components:{"crazypc:drive_id":40005}},{id:"crazypc:fan",count:1},{id:"crazypc:fan",count:1},{id:"crazypc:gpu_2",count:1},{}]}
fill 307 -60 313 324 -56 313 smooth_stone
summon item_frame 323 -57 312 {block_pos:[I;323,-57,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:cpu_1",count:1}}
summon item_frame 322 -57 312 {block_pos:[I;322,-57,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:cpu_2",count:1}}
summon item_frame 321 -57 312 {block_pos:[I;321,-57,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:cpu_3",count:1}}
summon item_frame 320 -57 312 {block_pos:[I;320,-57,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:ram_1",count:1}}
summon item_frame 319 -57 312 {block_pos:[I;319,-57,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:ram_2",count:1}}
summon item_frame 318 -57 312 {block_pos:[I;318,-57,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:ram_3",count:1}}
summon item_frame 317 -57 312 {block_pos:[I;317,-57,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:gpu_1",count:1}}
summon item_frame 316 -57 312 {block_pos:[I;316,-57,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:gpu_2",count:1}}
summon item_frame 315 -57 312 {block_pos:[I;315,-57,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:gpu_3",count:1}}
summon item_frame 314 -57 312 {block_pos:[I;314,-57,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:sound_card_1",count:1}}
summon item_frame 313 -57 312 {block_pos:[I;313,-57,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:sound_card_2",count:1}}
summon item_frame 312 -57 312 {block_pos:[I;312,-57,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:sound_card_3",count:1}}
summon item_frame 311 -57 312 {block_pos:[I;311,-57,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:fan",count:1}}
summon item_frame 310 -57 312 {block_pos:[I;310,-57,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:heatsink",count:1}}
summon item_frame 309 -57 312 {block_pos:[I;309,-57,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:water_block",count:1}}
summon item_frame 308 -57 312 {block_pos:[I;308,-57,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:coolant",count:1}}
summon item_frame 323 -58 312 {block_pos:[I;323,-58,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:hdd",count:1}}
summon item_frame 322 -58 312 {block_pos:[I;322,-58,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:ssd",count:1}}
summon item_frame 321 -58 312 {block_pos:[I;321,-58,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:nvme",count:1}}
summon item_frame 320 -58 312 {block_pos:[I;320,-58,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:floppy_disk",count:1}}
summon item_frame 319 -58 312 {block_pos:[I;319,-58,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:usb_stick_1",count:1}}
summon item_frame 318 -58 312 {block_pos:[I;318,-58,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:usb_stick_2",count:1}}
summon item_frame 317 -58 312 {block_pos:[I;317,-58,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:usb_stick_3",count:1}}
summon item_frame 316 -58 312 {block_pos:[I;316,-58,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:server_blade",count:1}}
summon item_frame 315 -58 312 {block_pos:[I;315,-58,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:monitor_stand",count:1}}
summon item_frame 314 -58 312 {block_pos:[I;314,-58,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:power_cable",count:1}}
summon item_frame 313 -58 312 {block_pos:[I;313,-58,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:water_pipe",count:1}}
summon item_frame 312 -58 312 {block_pos:[I;312,-58,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:manual",count:1}}
summon item_frame 311 -58 312 {block_pos:[I;311,-58,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:silver_ingot",count:1}}
summon item_frame 310 -58 312 {block_pos:[I;310,-58,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:broken_part",count:1}}
summon item_frame 323 -59 312 {block_pos:[I;323,-59,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:network_cable_white",count:1}}
summon item_frame 322 -59 312 {block_pos:[I;322,-59,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:network_cable_light_gray",count:1}}
summon item_frame 321 -59 312 {block_pos:[I;321,-59,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:network_cable_gray",count:1}}
summon item_frame 320 -59 312 {block_pos:[I;320,-59,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:network_cable_black",count:1}}
summon item_frame 319 -59 312 {block_pos:[I;319,-59,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:network_cable_brown",count:1}}
summon item_frame 318 -59 312 {block_pos:[I;318,-59,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:network_cable_red",count:1}}
summon item_frame 317 -59 312 {block_pos:[I;317,-59,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:network_cable_orange",count:1}}
summon item_frame 316 -59 312 {block_pos:[I;316,-59,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:network_cable_yellow",count:1}}
summon item_frame 315 -59 312 {block_pos:[I;315,-59,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:network_cable_lime",count:1}}
summon item_frame 314 -59 312 {block_pos:[I;314,-59,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:network_cable_green",count:1}}
summon item_frame 313 -59 312 {block_pos:[I;313,-59,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:network_cable_cyan",count:1}}
summon item_frame 312 -59 312 {block_pos:[I;312,-59,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:network_cable_light_blue",count:1}}
summon item_frame 311 -59 312 {block_pos:[I;311,-59,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:network_cable_blue",count:1}}
summon item_frame 310 -59 312 {block_pos:[I;310,-59,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:network_cable_purple",count:1}}
summon item_frame 309 -59 312 {block_pos:[I;309,-59,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:network_cable_magenta",count:1}}
summon item_frame 308 -59 312 {block_pos:[I;308,-59,312],Tags:["testbench"],Facing:2b,Fixed:1b,Invulnerable:1b,Item:{id:"crazypc:network_cable_pink",count:1}}
summon text_display 315.5 -55.8 312.5 {Tags:["testbench"],billboard:"vertical",text:"5  Alle Teile",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1.6f,1.6f,1.6f]}}
setworldspawn 316 -60 306 180 0
gamerule respawn_radius 0
time set day
