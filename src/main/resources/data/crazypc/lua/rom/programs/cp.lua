local tr = os.translate
local from, to = ...
if not from or not to then print(tr("Benutzung: cp <von> <nach>")) return end
local dst = shell.resolve(to)
if fs.exists(dst) and fs.isDir(dst) then dst = fs.combine(dst, fs.getName(from)) end
fs.copy(shell.resolve(from), dst)
