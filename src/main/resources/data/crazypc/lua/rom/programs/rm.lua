local tr = os.translate
local args = {...}
if #args == 0 then print(tr("Benutzung: rm <datei/ordner>")) return end
for _, a in ipairs(args) do
  local p = shell.resolve(a)
  if not fs.exists(p) then printError(tr("Nicht gefunden: ") .. a) else fs.delete(p) end
end
