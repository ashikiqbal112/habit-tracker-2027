//go:build windows

// Habit Tracker 2027 for Windows.
// Created by Md. Ashik Iqbal, Founder, Anubidya Lab Bangladesh.
//
// The program opens the tracker page in its own window using the Microsoft Edge
// WebView2 component that is part of Windows. Ticks are stored on this computer.
package main

import (
	_ "embed"
	"net/url"
	"os"
	"path/filepath"
	"unsafe"

	"github.com/jchv/go-webview2"
	"golang.org/x/sys/windows"
)

//go:embed index.html
var page []byte

const title = "Habit Tracker 2027"

var (
	user32          = windows.NewLazySystemDLL("user32.dll")
	getDpiForSystem = user32.NewProc("GetDpiForSystem")
	getMetrics      = user32.NewProc("GetSystemMetrics")
	findWindow      = user32.NewProc("FindWindowW")
	isIconic        = user32.NewProc("IsIconic")
	showWindow      = user32.NewProc("ShowWindow")
	setForeground   = user32.NewProc("SetForegroundWindow")
)

// windowSize fits the window to the screen, allowing for Windows display scaling.
func windowSize() (uint, uint) {
	dpi := uintptr(96)
	if getDpiForSystem.Find() == nil {
		if v, _, _ := getDpiForSystem.Call(); v != 0 {
			dpi = v
		}
	}
	screenW, _, _ := getMetrics.Call(0)
	screenH, _, _ := getMetrics.Call(1)
	w := uint(1150 * dpi / 96)
	h := uint(860 * dpi / 96)
	if max := uint(screenW) * 94 / 100; max > 0 && w > max {
		w = max
	}
	if max := uint(screenH) * 90 / 100; max > 0 && h > max {
		h = max
	}
	return w, h
}

func message(text string) {
	t, _ := windows.UTF16PtrFromString(text)
	c, _ := windows.UTF16PtrFromString(title)
	_, _ = windows.MessageBox(0, t, c, windows.MB_OK|windows.MB_ICONINFORMATION)
}

// openInBrowser is the way out if the window cannot be made.
func openInBrowser(path string) {
	verb, _ := windows.UTF16PtrFromString("open")
	file, _ := windows.UTF16PtrFromString(path)
	if err := windows.ShellExecute(0, verb, file, nil, nil, windows.SW_SHOWNORMAL); err != nil {
		message("The tracker could not be opened. The page is here:\n" + path)
	}
}

// alreadyOpen brings the running window to the front. Two copies at once could
// overwrite each other's ticks.
func alreadyOpen() bool {
	name, _ := windows.UTF16PtrFromString(`Local\AnubidyaLab.HabitTracker2027`)
	// The handle is kept open on purpose: Windows frees it when the program ends.
	if _, err := windows.CreateMutex(nil, false, name); err != windows.ERROR_ALREADY_EXISTS {
		return false
	}
	class, _ := windows.UTF16PtrFromString("webview")
	caption, _ := windows.UTF16PtrFromString(title)
	if hwnd, _, _ := findWindow.Call(uintptr(unsafe.Pointer(class)), uintptr(unsafe.Pointer(caption))); hwnd != 0 {
		if minimised, _, _ := isIconic.Call(hwnd); minimised != 0 {
			showWindow.Call(hwnd, 9) // SW_RESTORE
		}
		setForeground.Call(hwnd)
	}
	return true
}

func main() {
	if alreadyOpen() {
		return
	}
	base, err := os.UserCacheDir() // C:\Users\<name>\AppData\Local
	if err != nil {
		message("Windows did not give a folder to store the tracker: " + err.Error())
		return
	}
	dir := filepath.Join(base, "HabitTracker2027")
	if err := os.MkdirAll(dir, 0o700); err != nil {
		message("Could not create the folder:\n" + dir)
		return
	}
	// Written on every start, so a newer version of the program shows its newer screens.
	// The ticks are kept separately, in the "data" folder.
	file := filepath.Join(dir, "tracker.html")
	if err := os.WriteFile(file, page, 0o600); err != nil {
		message("Could not write the file:\n" + file)
		return
	}

	width, height := windowSize()
	w := webview2.NewWithOptions(webview2.WebViewOptions{
		AutoFocus: true,
		DataPath:  filepath.Join(dir, "data"),
		WindowOptions: webview2.WindowOptions{
			Title:  title,
			Width:  width,
			Height: height,
			IconId: 1,
			Center: true,
		},
	})
	if w == nil {
		message("This computer is missing the Microsoft Edge WebView2 Runtime.\n\n" +
			"The tracker will open in your web browser instead. You can install the runtime " +
			"from Microsoft's website to get its own window.")
		openInBrowser(file)
		return
	}
	defer w.Destroy()
	address := url.URL{Scheme: "file", Path: "/" + filepath.ToSlash(file)}
	w.Navigate(address.String())
	w.Run()
}
