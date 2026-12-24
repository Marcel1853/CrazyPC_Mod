-- Stromverbrauch aller Geräte im Netzwerk; läuft auch auf einem Monitor: monitor <seite> strom watch
local tr = os.translate
local watch = ... == "watch"
local function show()
  local w, h = term.getSize()
  local list, sum = network.getEnergyDevices(), 0
  table.sort(list, function(a, b) if a.usage ~= b.usage then return a.usage > b.usage end return a.name < b.name end)
  for _, d in ipairs(list) do sum = sum + d.usage end
  local function row(left, right, color)
    term.setTextColor(term.isColor() and color or colors.white)
    left = left:sub(1, math.max(1, w - #right - 1))
    print(left .. string.rep(" ", w - #left - #right - 1) .. right)
  end
  row(tr("Verbrauch im Netz"), string.format("%.1f FE/t", sum), colors.yellow)
  local most = math.max(1, h - (watch and 3 or 4))
  if #list > most then most = most - 1 end
  for i = 1, math.min(#list, most) do
    local d = list[i]
    row(d.name, d.on and string.format("%.1f", d.usage) or tr("aus"), d.on and colors.white or colors.lightGray)
  end
  if #list > most then row(string.format(tr("… und %d weitere"), #list - most), "", colors.lightGray) end
  term.setTextColor(colors.white)
end
if not watch then show() return end
while true do
  term.clear()
  term.setCursorPos(1, 1)
  show()
  write((tr("\nBeenden mit Strg+T"):gsub("\n", "")))
  sleep(1)
end
