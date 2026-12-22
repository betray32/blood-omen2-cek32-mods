# Lists the display modes Direct3D 8 reports for the primary adapter, one per line:
# index width height refreshRate format
# The game is 32-bit, so run this with the 32-bit PowerShell (SysWOW64).
$ErrorActionPreference = 'Stop'
Add-Type -TypeDefinition @"
using System; using System.Collections.Generic; using System.Runtime.InteropServices;
public static class D3D8 {
  [DllImport("d3d8.dll")] static extern IntPtr Direct3DCreate8(uint sdk);
  [StructLayout(LayoutKind.Sequential)] struct Mode { public uint W, H, Hz, Format; }
  [UnmanagedFunctionPointer(CallingConvention.StdCall)] delegate uint Count(IntPtr self, uint adapter);
  [UnmanagedFunctionPointer(CallingConvention.StdCall)] delegate int Enum(IntPtr self, uint adapter, uint i, out Mode m);
  static T Method<T>(IntPtr obj, int slot) {
    IntPtr p = Marshal.ReadIntPtr(Marshal.ReadIntPtr(obj), slot * IntPtr.Size);
    return (T)(object)Marshal.GetDelegateForFunctionPointer(p, typeof(T));
  }
  public static List<string> List() {
    var d = Direct3DCreate8(220); var r = new List<string>();
    uint n = Method<Count>(d, 6)(d, 0); var e = Method<Enum>(d, 7);
    for (uint i = 0; i < n; i++) { Mode m; e(d, 0, i, out m); r.Add(i + " " + m.W + " " + m.H + " " + m.Hz + " " + m.Format); }
    return r;
  }
}
"@
[D3D8]::List()
