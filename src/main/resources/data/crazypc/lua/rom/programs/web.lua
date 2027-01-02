-- Zeigt, ob dieser Computer ins Internet darf, und ruft Seiten ab
local tr = os.translate
local args = {...}
local first = args[1]
if not first then
  local ok, why = web.allowed()
  if ok then
    local left, all = web.left()
    print(tr("Eigene Internet-Anfragen: erlaubt"))
    print(tr("Noch frei in dieser Minute: ") .. math.floor(left) .. " / " .. math.floor(all))
  else
    printError(why)
  end
  print(tr("Benutzung: web <adresse> [datei]"))
  return
end

-- Sonst riefe ein Gast Seiten mit der Erlaubnis des Besitzers ab
local guest = web.guest()
if guest then printError(guest .. tr(" darf hier nicht ins Internet")) return end

if args[2] then
  local path = shell.resolve(args[2])
  if fs.exists(path) then printError(tr("Gibt es schon: ") .. "/" .. path) return end
  local ok, err = web.save(first, path)
  if ok then print(tr("Gespeichert: ") .. "/" .. path) else printError(err) end
  return
end
local a, err = web.get(first)
if not a then printError(err) return end
print(math.floor(a.code) .. "  " .. (a.headers["content-type"] or ""))
print(a.text:sub(1, 1500))
