# Making the full subtitles and the sharper textures

Both come from the game, so they are not published: you make them from your own copy. It takes a while, but only once;
then you can [take them to your other PCs](install.md#another-pc-with-your-textures-and-captions).

Run the commands in PowerShell, in this project's folder. Replace `<game>` with the game's folder, and `work` with a
folder that has a few free gigabytes. You can delete it at the end, except for `es.txt`, your translation.

## Subtitles

**You need:** Python and an NVIDIA graphics card.

1. Install the tools:

   ```powershell
   pip install faster-whisper "av<17" nvidia-cublas-cu12 nvidia-cudnn-cu12
   ```

2. Download the faster-whisper
   [`large-v3` model](https://huggingface.co/Systran/faster-whisper-large-v3) (about 3 GB) into `work\models\large-v3`.
3. Extract the voices. Each word after `work` is an area (`sl` is the Slums); list only the ones you want:

   ```powershell
   python tools\subtitles\extract.py "<game>\DATA" work sl sd lc[0-9a-z]* uc[0-9a-z]* wh iq_[0-9a-z]* ep cy[0-9a-z]* sk[0-9a-z]* dv hc_[0-9a-z]* [a-z]+arena[0-9]* devicesanctuary
   ```

4. Turn them into text:

   ```powershell
   python tools\subtitles\transcribe.py work
   ```

5. Write the Spanish translation in `work\es.txt`, one `key|text` per line. The keys are the ones in
   `work\transcript.json`, and a line without a translation gets no caption in either language.
6. Create the captions, which go to `subtitles\local`:

   ```powershell
   python tools\subtitles\make_cnv.py work .
   ```

7. [Install them](#install-the-result).

Speech recognition makes mistakes, so review the text. Grunts, screams and some background chatter get no caption.

## Sharper textures and letters

**You need:** Python, a 32-bit GCC such as [w64devkit](https://github.com/skeeto/w64devkit) (the `x86` download), and the
ncnn version of [Real-ESRGAN](https://github.com/xinntao/Real-ESRGAN), with `gcc` and `realesrgan-ncnn-vulkan` on your `PATH`.
The result takes about 800 MB.

**First**, if you already use the launcher: choose **Text & buttons → Button hints → Original**, press **PLAY** and quit
the game. The letters are made from the game's own button pictures, and the other choices replace them.

1. Install the Python tools and build the small library that shows the new textures:

   ```powershell
   pip install numpy av
   New-Item -ItemType Directory -Force textures\local
   gcc -O2 -shared -static -s -o textures\local\d3d9.dll native\textures.c native\textures.def -ldxguid "-Wl,--enable-stdcall-fixup"
   ```

2. Extract the textures and enlarge them. This is the slow part:

   ```powershell
   python tools\textures\upscale.py extract "<game>\DATA" work
   realesrgan-ncnn-vulkan -i work\in -o work\out -n realesrgan-x4plus -s 4
   ```

3. Pack them, then make the skies and the letters, which do not use the model:

   ```powershell
   python tools\textures\upscale.py pack work textures\local\cek32-textures
   python tools\textures\upscale.py skies "<game>\DATA" textures\local\cek32-textures
   python tools\textures\upscale.py font "<game>\DATA" textures\local\cek32-letters
   ```

4. [Install them](#install-the-result), then switch them on in the launcher's **Mods** tab.

For letters alone, skip step 2 and the first two commands of step 3.

Animated water, skies and the textures the model makes worse get a plain sharpening that adds no new detail. Pictures
under 32 pixels, such as glows, keep the original. How it works is explained at the top of
[`native/textures.c`](../native/textures.c).

## Install the result

Run `install.cmd` in this same folder. It copies what is in `textures\local` and `subtitles\local` to the launcher.
