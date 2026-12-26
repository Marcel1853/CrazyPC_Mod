// CrazyPC with KubeJS: put this file into kubejs/server_scripts, then /reload and restart the computer.

// A library for all computers. Lua: pack.greet("Alex"), pack.players()
CrazyPC.library('pack', lib => {
  lib.add('greet', (computer, args) => 'Hello ' + args.getString(0, 'you') + ' from computer ' + computer.id())
  lib.add('players', (computer, args) => {
    let names = []
    computer.level().players.forEach(p => names.push(p.username))
    return names
  })
})

// Commands for a block (or a tag like '#minecraft:campfires'). Lua: peripheral.find("composter").getStatus()
CrazyPC.block('minecraft:composter', 'composter', list => {
  list.add('getStatus', (block, args) => {
    let level = block.state().getValue(Java.loadClass('net.minecraft.world.level.block.ComposterBlock').LEVEL)
    return { level: level, full: level == 8 }
  })
})

// A program for all computers, started with its name
CrazyPC.program('welcome', 'print(pack.greet(...))')

// A small language that is translated to Lua: files ending in .say, every line is printed
CrazyPC.language('say', 'Say', (source, path) => source.split('\n').map(l => 'print(' + JSON.stringify(l) + ')').join('\n'))
