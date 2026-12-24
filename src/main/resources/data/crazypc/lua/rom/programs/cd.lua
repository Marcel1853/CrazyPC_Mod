local tr = os.translate
local target = ... or ""
local p = shell.resolve(target)
if fs.exists(p) and fs.isDir(p) then shell.setDir(p) else printError(tr("Kein Verzeichnis: ") .. target) end
