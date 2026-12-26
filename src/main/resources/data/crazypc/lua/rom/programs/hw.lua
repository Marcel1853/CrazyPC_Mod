-- Hardware- und Auslastungsanzeige
local tr = os.translate
local function bar(pct, width)
  local n = math.floor(pct / 100 * width + 0.5)
  return string.rep("#", n) .. string.rep(".", width - n)
end
local function line(name, pct, extra)
  local c = pct > 85 and colors.red or pct > 60 and colors.orange or colors.lime
  write(string.format("%-8s", name))
  if term.isColor() then term.setTextColor(c) end
  write("[" .. bar(pct, 12) .. "]")
  term.setTextColor(colors.white)
  print(string.format(" %5.1f%% %s", pct, extra or ""))
end
local watch = ... == "watch"
repeat
  if watch then term.clear(); term.setCursorPos(1, 1) end
  local p = hw.getParts()
  print("CPU: " .. tostring(p.cpu) .. " (" .. hw.getCpuSpeed() .. tr(" Befehle/Tick)"))
  print("RAM: " .. table.concat(p.ram, ", ") .. tr("   Speicher: ") .. tostring(p.storage or tr("keiner")))
  print(tr("Grafik: ") .. (p.gpu and (p.gpu .. tr(" (bis ") .. gpu.getMaxMonitors() .. tr(" Monitore)")) or tr("keine (Graustufen, 1 Monitor)")))
  print(tr("Ton: ") .. (p.sound and (p.sound .. tr(" (bis ") .. music.getMaxSpeakers() .. tr(" Boxen)")) or tr("keine Soundkarte")))
  print(tr("Kühlung: ") .. (#p.cooling > 0 and table.concat(p.cooling, ", ") or tr("keine")))
  if #p.expansion > 0 then print(tr("Erweiterung: ") .. table.concat(p.expansion, ", ")) end
  print()
  line("CPU", hw.getCpuUsage())
  line("RAM", hw.getRamUsage(), string.format("%d/%d KB", hw.getRamUsed() // 1024, hw.getRamTotal() // 1024))
  if p.storage then
    local cap = fs.getCapacity("")
    line("Disk", cap > 0 and (cap - fs.getFreeSpace("")) * 100 / cap or 0, string.format(tr("%d KB frei"), fs.getFreeSpace("") // 1024))
  end
  if hw.isEnergyEnabled() then
    line(tr("Energie"), hw.getEnergy() * 100 / hw.getEnergyCapacity(), string.format("%d FE %.1f/t", hw.getEnergy(), hw.getEnergyUsage()))
  end
  if hw.isHeatEnabled() then
    line(tr("Hitze"), math.min(100, hw.getTemperature() * 100 / hw.getMaxTemperature()), string.format("%.1f °C", hw.getTemperature()))
  end
  if watch then print(tr("\nBeenden mit Strg+T")) sleep(1) end
until not watch
