-- Interaktive Lua-Konsole
local tr = os.translate
local env = setmetatable({exit = function() error("__exit__", 0) end}, {__index = _G})
local history = {}
print(tr("Lua-Konsole. 'exit()' zum Beenden."))
while true do
  if term.isColor() then term.setTextColor(colors.yellow) end
  write("lua> ")
  term.setTextColor(colors.white)
  local ok, line = pcall(read, nil, history)
  if not ok then print() return end
  if line:match("%S") then
    history[#history + 1] = line
    local f, err = load("return " .. line, "lua", "t", env)
    if not f then f, err = load(line, "lua", "t", env) end
    if not f then
      printError(err)
    else
      local r = table.pack(pcall(f))
      if not r[1] then
        if r[2] == "__exit__" then return end
        printError(r[2])
      elseif r.n > 1 then
        local out = {}
        for i = 2, r.n do
          local v = r[i]
          out[#out + 1] = type(v) == "table" and select(2, pcall(textutils.serialize, v)) or tostring(v)
        end
        print(table.concat(out, "\t"))
      end
    end
  end
end
