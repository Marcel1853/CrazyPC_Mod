local tr = os.translate
local side, prog = ...
if not side or not prog then print(tr("Benutzung: monitor <seite> <programm> [argumente]")) return end
if peripheral.getType(side) ~= "monitor" then printError(tr("Kein Monitor an ") .. side) return end
local mon = peripheral.wrap(side)
local old = term.redirect(mon)
local ok, err = pcall(shell.run, table.concat({select(2, ...)}, " "))
term.redirect(old)
if not ok then printError(err) end
