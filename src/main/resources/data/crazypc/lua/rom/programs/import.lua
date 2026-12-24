-- Programme von Pastebin und GitHub holen
local tr = os.translate
local args = {...}
local runNow = args[1] == "run"
if runNow then table.remove(args, 1) end
local address = args[1]
if not address then
  print(tr("Benutzung: import <adresse> [datei]"))
  print(tr("Ohne Speichern starten: import run <adresse> [werte]"))
  print(tr("Adresse: Pastebin-Code, GitHub-Seite oder nutzer/projekt/datei.lua"))
  return
end

local url, name = http.resolve(address)
if not url then printError(name) return end
local path = shell.resolve(args[2] or name)
if not runNow and fs.exists(path) then printError(tr("Gibt es schon: ") .. "/" .. path) return end

print(tr("Lade ") .. url)
local h, err = http.get(url)
if not h then printError(err) return end
local text = h.readAll() or ""
local start = text:sub(1, 200):lower()
if start:match("^%s*<!doctype") or start:match("^%s*<html") then
  printError(tr("Das ist eine Internetseite, kein Programm"))
  return
end

if runNow then
  local env = setmetatable({shell = shell, arg = {[0] = name, table.unpack(args, 2)}}, {__index = _G})
  local f, e = load(text, name, "t", env)
  if not f then printError(e) return end
  f(table.unpack(args, 2))
  return
end
local f, e = fs.open(path, "w")
if not f then printError(e) return end
f.write(text)
f.close()
print(tr("Gespeichert: ") .. "/" .. path)
