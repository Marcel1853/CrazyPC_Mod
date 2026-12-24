local tr = os.translate
print(tr("Tag ") .. os.day() .. ", " .. textutils.formatTime(os.time(), true) .. tr(" Uhr"))
