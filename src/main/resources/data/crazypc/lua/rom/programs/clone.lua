-- Umzug: alle Dateien vom Computer auf eine neue Festplatte im Laufwerk (oder andersherum)
local tr = os.translate
local from, to = ...
if from == "help" or (from and not to and not fs.exists(from)) then
  print(tr("Benutzung: clone [von] [nach]"))
  print(tr("Ohne Angaben: vom Computer auf /disk"))
  return
end
if from and not to then from, to = "/", from end
from, to = shell.resolve(from or "/"), shell.resolve(to or "/disk")
if not fs.isDir(to) then
  printError(tr("Nicht gefunden: ") .. "/" .. to)
  print(tr("Steck die neue Festplatte zuerst in ein Laufwerk am Computer."))
  return
end
local ok, copied, skipped = pcall(fs.transfer, from, to)
if not ok then printError(copied) return end
print(copied .. (copied == 1 and tr(" Datei kopiert") or tr(" Dateien kopiert")))
if skipped > 0 then print(skipped .. tr(" gab es dort schon, sie blieben unverändert")) end
if to == "disk" then print(tr("Jetzt Computer ausschalten und die neue Festplatte einbauen.")) end
