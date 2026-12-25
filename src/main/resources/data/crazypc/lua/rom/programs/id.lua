local tr = os.translate
print(tr("Computer-ID: ") .. os.getComputerID())
if os.getDriveID() then print(tr("Laufwerk") .. ": " .. os.getDriveID()) end
local label = os.getComputerLabel()
if label then print("Name: " .. label) end
