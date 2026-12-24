-- Zeigt die zuletzt eingetippten Befehle
for i, line in ipairs(shell.history()) do print(i .. "  " .. line) end
