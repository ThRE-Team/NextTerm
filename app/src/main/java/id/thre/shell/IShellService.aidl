package id.thre.shell;

import android.os.Bundle;

interface IShellService {
    Bundle exec(String cmd) = 1;
    void destroy() = 16777114; // Wajib untuk membersihkan proses UserService Shizuku
}
