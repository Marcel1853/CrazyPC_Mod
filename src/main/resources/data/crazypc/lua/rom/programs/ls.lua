local tr = os.translate
local args = {...}
local all = args[1] == "-a" or args[2] == "-a"
local dir = shell.resolve(args[1] == "-a" and args[2] or args[1] ~= "-a" and args[1] or "")
if not fs.exists(dir) or not fs.isDir(dir) then printError(tr("Kein Verzeichnis: ") .. dir) return end
local dirs, files = {}, {}
for _, n in ipairs(fs.list(dir)) do
  if n:sub(1, 1) ~= "." or all then
    if fs.isDir(fs.combine(dir, n)) then dirs[#dirs + 1] = n else files[#files + 1] = n end
  end
end
local old = term.getTextColor()
if term.isColor() then term.setTextColor(colors.lime) end
textutils.tabulate(dirs)
term.setTextColor(old)
textutils.tabulate(files)
