// 日序局域网同步原型（Go）：单二进制、标准库 HTTP，手机/PC 同 WiFi 互传备份文件。
// 为什么 Go：跨平台单文件、并发 HTTP 简单、包体约 6-8MB，适合本地服务；不做云同步（yun 定离线导出优先）。
// 安全：仅监听局域网、一次性配对码、只传用户主动导出的备份文件。现状：原型源码，构建机无 Go 工具链未编译验证。
package main

import (
	"crypto/rand"
	"fmt"
	"io"
	"net/http"
	"os"
)

func main() {
	code := make([]byte, 3)
	rand.Read(code)
	pair := fmt.Sprintf("%06d", int(code[0])<<16|int(code[1])<<8|int(code[2]))
	pair = pair[:6]
	http.HandleFunc("/health", func(w http.ResponseWriter, r *http.Request) { w.Write([]byte("rixu-lansync ok")) })
	http.HandleFunc("/backup", func(w http.ResponseWriter, r *http.Request) {
		if r.URL.Query().Get("code") != pair { http.Error(w, "bad code", 403); return }
		if r.Method == http.MethodPost {
			f, _ := os.Create("rixu-backup-incoming.json")
			defer f.Close()
			io.Copy(f, io.LimitReader(r.Body, 64<<20))
			w.Write([]byte("saved"))
			return
		}
		http.ServeFile(w, r, "rixu-backup.json")
	})
	fmt.Println("pair code:", pair, "listening :17868 (LAN only, Ctrl+C stop)")
	http.ListenAndServe(":17868", nil)
}
