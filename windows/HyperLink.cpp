#define WIN32_LEAN_AND_MEAN
#include <winsock2.h>
#include <ws2tcpip.h>
#include <windows.h>
#include <cstdint>
#include <cstdio>
#include <unordered_set>
#include <iostream>
#pragma comment(lib, "Ws2_32.lib")

int main() {
    WSADATA wsa{};
    if (WSAStartup(MAKEWORD(2,2), &wsa) != 0) { std::cerr << "WSAStartup failed\n"; return 1; }
    SOCKET s = socket(AF_INET, SOCK_DGRAM, IPPROTO_UDP);
    if (s == INVALID_SOCKET) { std::cerr << "socket failed\n"; WSACleanup(); return 1; }
    sockaddr_in addr{}; addr.sin_family = AF_INET; addr.sin_port = htons(5201); addr.sin_addr.s_addr = htonl(INADDR_ANY);
    if (bind(s, (sockaddr*)&addr, sizeof(addr)) == SOCKET_ERROR) { std::cerr << "Bind failed. Is port 5201 in use?\n"; closesocket(s); WSACleanup(); return 1; }
    std::cout << "HyperLink UDP receiver listening on port 5201\n";
    std::cout << "On Android, enter this PC's IPv4 address and start a test.\n";
    char buf[2048]; sockaddr_in peer{}; int peerLen = sizeof(peer);
    uint64_t bytes = 0, packets = 0; std::unordered_set<uint64_t> seen;
    for (;;) {
        int n = recvfrom(s, buf, sizeof(buf), 0, (sockaddr*)&peer, &peerLen);
        if (n == SOCKET_ERROR) { std::cerr << "recvfrom error\n"; continue; }
        if (n >= 16) {
            uint64_t seq; memcpy(&seq, buf, 8);
            // Android sends sequence numbers in network-independent big-endian byte order.
            uint64_t v = 0; for (int i=0;i<8;i++) v = (v<<8) | (uint8_t)buf[i];
            if (v == UINT64_MAX) {
                uint64_t total = bytes, count = packets;
                uint8_t reply[16];
                for(int i=0;i<8;i++){ reply[i]=(uint8_t)(total>>(56-8*i)); reply[8+i]=(uint8_t)(count>>(56-8*i)); }
                sendto(s, (const char*)reply, 16, 0, (sockaddr*)&peer, peerLen);
                double mbps = total * 8.0 / 1000000.0 / 10.0;
                std::cout << "Test complete: " << total/1000000.0 << " MB received; " << count << " unique packets. Approx Mbps (10s): " << mbps << "\n";
                bytes=0; packets=0; seen.clear();
            } else {
                bytes += (uint64_t)n;
                if (seen.insert(v).second) packets++;
            }
        } else bytes += (uint64_t)n;
    }
    closesocket(s); WSACleanup(); return 0;
}
