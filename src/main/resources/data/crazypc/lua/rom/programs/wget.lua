-- Wie bei CC:Tweaked: wget <adresse> [datei], wget run <adresse> [werte]
if not ... then
  print(os.translate("Benutzung: wget <adresse> [datei]"))
  return
end
shell.run("import", ...)
