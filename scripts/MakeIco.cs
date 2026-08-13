using System;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;
using System.IO;

class MakeIco {
    static void Main(string[] args) {
        string src = args[0];
        string destIco = args[1];
        string destPng = args.Length > 2 ? args[2] : null;

        using (Image original = Image.FromFile(src))
        using (Bitmap master = new Bitmap(256, 256, PixelFormat.Format32bppArgb)) {
            using (Graphics g = Graphics.FromImage(master)) {
                g.InterpolationMode = InterpolationMode.HighQualityBicubic;
                g.SmoothingMode = SmoothingMode.HighQuality;
                g.PixelOffsetMode = PixelOffsetMode.HighQuality;
                g.Clear(Color.Transparent);
                // Crop the watermark in the lower-right by taking the inner tile only.
                int cut = Math.Max(8, original.Width / 28);
                Rectangle srcRect = new Rectangle(cut, cut, original.Width - cut * 2, original.Height - cut * 2 - cut / 2);
                g.DrawImage(original, new Rectangle(0, 0, 256, 256), srcRect, GraphicsUnit.Pixel);
            }
            if (!string.IsNullOrEmpty(destPng)) {
                master.Save(destPng, ImageFormat.Png);
            }

            int[] sizes = { 16, 24, 32, 48, 64, 128, 256 };
            byte[][] pngs = new byte[sizes.Length][];
            for (int i = 0; i < sizes.Length; i++) {
                using (Bitmap b = new Bitmap(sizes[i], sizes[i], PixelFormat.Format32bppArgb))
                using (Graphics g = Graphics.FromImage(b))
                using (MemoryStream ms = new MemoryStream()) {
                    g.InterpolationMode = InterpolationMode.HighQualityBicubic;
                    g.Clear(Color.Transparent);
                    g.DrawImage(master, 0, 0, sizes[i], sizes[i]);
                    b.Save(ms, ImageFormat.Png);
                    pngs[i] = ms.ToArray();
                }
            }

            using (FileStream fs = File.Create(destIco))
            using (BinaryWriter bw = new BinaryWriter(fs)) {
                bw.Write((short)0);
                bw.Write((short)1);
                bw.Write((short)sizes.Length);
                int offset = 6 + 16 * sizes.Length;
                for (int i = 0; i < sizes.Length; i++) {
                    int s = sizes[i];
                    bw.Write((byte)(s >= 256 ? 0 : s));
                    bw.Write((byte)(s >= 256 ? 0 : s));
                    bw.Write((byte)0);
                    bw.Write((byte)0);
                    bw.Write((short)1);
                    bw.Write((short)32);
                    bw.Write(pngs[i].Length);
                    bw.Write(offset);
                    offset += pngs[i].Length;
                }
                for (int i = 0; i < pngs.Length; i++) {
                    bw.Write(pngs[i]);
                }
            }
        }
        Console.WriteLine("Wrote " + destIco + " (" + new FileInfo(destIco).Length + " bytes)");
    }
}
