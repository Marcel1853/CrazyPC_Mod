local tr = os.translate
print(tr("Computer-ID: ") .. os.getComputerID())
local label = os.getComputerLabel()
if label then print("Name: " .. label) end
