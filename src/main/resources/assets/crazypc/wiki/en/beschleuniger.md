# Compute Accelerator
Does heavy computing for which a Lua program would take far too long.

@items crazypc:accelerator

## Setup
Place it next to the computer or connect it with a [network cable](leitungen). Right-click opens the window: it shows the jobs done, and you can encrypt and decrypt a text there yourself.

## Encrypting and checking
| Function | Effect |
|---|---|
| `encrypt(text, key)` | encrypts with AES, the result is normal text |
| `decrypt(text, key)` | makes it readable again; `nil` if the key is wrong |
| `hash(text[, method])` | checksum: `sha256`, `sha512`, `sha1`, `md5`, `crc32` |
| `hashFile(file[, method])` | checksum of a file |
| `hmac(text, key)` | checksum that is only right with the key |
| `random(from, to)`, `token([bytes])` | unpredictable number or key |

```lua
local r = peripheral.find("accelerator")
local secret = r.encrypt("The storage is below the mill", "my password")
print(secret)
print(r.decrypt(secret, "my password"))
```

## Packing
`compress(text)` makes long texts smaller, `decompress(text)` brings them back. `encode(text)` and `decode(text)` convert to Base64 and back.

## Shrinking music
`convertAudio(from, to[, rate, bits])` turns mp3, ogg or wav into a small WAV.
```lua
r.convertAudio("/musik/song.mp3", "/disk/song.wav", 8000)
```
With 8000 and 8 bits, about 16 seconds fit on a floppy disk and 4 minutes on a USB stick with 2 MB. It then sounds like an old radio.

> Note: A text can have at most 2 million characters, and your computer needs enough RAM for it.
