# HyperLink

HyperLink is an experimental Windows ↔ Android Wi-Fi throughput benchmark.

## Quick test
1. Download the Windows artifact from the **Actions → Build HyperLink → latest successful run** page.
2. Extract `HyperLink-Windows.zip` and run `HyperLink.exe` on Windows. Allow UDP port 5201 through Windows Firewall on a trusted private network.
3. Install `HyperLink.apk` from the Android artifact.
4. Put both devices on the same Wi-Fi network. Find the Windows IPv4 address with `ipconfig`.
5. Enter that IP in Android, keep port 5201, and start a 10-second test.

The first MVP measures Android → Windows UDP throughput and receiver-observed datagram loss. It is a benchmark, **not yet a reliable file-transfer implementation**. UDP can lose or reorder packets; no file integrity or retransmission is implemented yet. 60 MB/s is a target, not a guarantee.

## Network
Uses UDP datagrams with a sequence number and receiver-side unique packet counting. Keep tests on a trusted private LAN. The app does not request internet access.
