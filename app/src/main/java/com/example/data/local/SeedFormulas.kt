package com.example.data.local

object SeedFormulas {
    val items: List<FormulaEntity> = listOf(
        FormulaEntity(
            id = "f_sub_01",
            topic = NetTopic.SUBNETTING.key,
            titleBn = "ব্যবহারযোগ্য হোস্ট সংখ্যা (Usable Hosts per Subnet)",
            formulaEn = "Usable Hosts = 2^h - 2   (where h = 32 - Prefix)",
            exampleEn = "For /26: h = 32 - 26 = 6 => 2^6 - 2 = 62 Hosts",
            explanationBn = "প্রতিটি সাবনেটে প্রথম IP (Network ID) ও শেষ IP (Broadcast Address) বাদ দিয়ে ব্যবহারযোগ্য হোস্ট IP পাওয়া যায়।",
            version = 1
        ),
        FormulaEntity(
            id = "f_sub_02",
            topic = NetTopic.SUBNETTING.key,
            titleBn = "সাবনেট সংখ্যা নির্ণয় (Number of Subnets)",
            formulaEn = "Number of Subnets = 2^s   (where s = borrowed network bits)",
            exampleEn = "From /24 to /27: s = 27 - 24 = 3 => 2^3 = 8 Subnets",
            explanationBn = "মূল নেটওয়ার্ক থেকে যতগুলো হোস্ট বিট ধার (borrow) নেওয়া হয়, তার ২-এর ঘাতই মোট সাবনেট সংখ্যা।",
            version = 1
        ),
        FormulaEntity(
            id = "f_sub_03",
            topic = NetTopic.SUBNETTING.key,
            titleBn = "ব্লক সাইজ বা ম্যাজিক নম্বর (Subnet Block Size)",
            formulaEn = "Block Size = 256 - Interesting Octet of Subnet Mask",
            exampleEn = "Mask 255.255.255.224 (/27) => 256 - 224 = 32 (0, 32, 64, 96...)",
            explanationBn = "যে অকটেটে সাবনেট মাস্ক ২৫৫ বা ০ নয়, সেটিকে ২৫৬ থেকে বিয়োগ করলে প্রতিটি সাবনেটের রেঞ্জের ব্যবধান পাওয়া যায়।",
            version = 1
        ),
        FormulaEntity(
            id = "f_sub_04",
            topic = NetTopic.SUBNETTING.key,
            titleBn = "ওয়াইল্ডকার্ড মাস্ক (Wildcard Mask for ACL & OSPF)",
            formulaEn = "Wildcard Mask = 255.255.255.255 - Subnet Mask",
            exampleEn = "255.255.255.255 - 255.255.255.192 (/26) = 0.0.0.63",
            explanationBn = "OSPF নেটওয়ার্ক স্টেটমেন্ট এবং Cisco ACL-এ কোন বিটগুলো ম্যাচ করবে (0) আর কোনগুলো উপেক্ষা করবে (1) তা বোঝাতে ব্যবহৃত হয়।",
            version = 1
        ),
        FormulaEntity(
            id = "f_cli_01",
            topic = NetTopic.CLI_TOOLS.key,
            titleBn = "ট্রান্সমিশন ডিলে (Transmission Delay)",
            formulaEn = "T_trans = L / R   (L in bits, R in bps)",
            exampleEn = "1500 Bytes on 10 Mbps => (1500*8) / 10^7 = 1.2 ms",
            explanationBn = "একটি সম্পূর্ণ প্যাকেটের সব বিট লিংকে পুশ করতে রাউটার বা নিকের যে সময় লাগে; প্যাকেট সাইজকে বিটে নিতে ৮ দিয়ে গুণ করতে হয়।",
            version = 1
        ),
        FormulaEntity(
            id = "f_cli_02",
            topic = NetTopic.CLI_TOOLS.key,
            titleBn = "প্রোপাগেশন ডিলে (Propagation Delay)",
            formulaEn = "T_prop = d / s   (d = distance in meters, s = speed m/s)",
            exampleEn = "d = 200 km, s = 2x10^8 m/s => 200,000 / 2x10^8 = 1 ms",
            explanationBn = "একটি সিগন্যাল মাধ্যমের মধ্য দিয়ে এক প্রান্ত থেকে অন্য প্রান্তে পৌঁছাতে যে সময় নেয়।",
            version = 1
        ),
        FormulaEntity(
            id = "f_cli_03",
            topic = NetTopic.CLI_TOOLS.key,
            titleBn = "মোট এন্ড-টু-এন্ড নোডাল ডিলে (Total Nodal Delay)",
            formulaEn = "d_nodal = d_proc + d_queue + d_trans + d_prop",
            exampleEn = "Processing + Queuing + Transmission + Propagation",
            explanationBn = "একটি প্যাকেট এক হপ অতিক্রম করতে মোট ৪ ধরনের দেরির সম্মুখীন হয়।",
            version = 1
        ),
        FormulaEntity(
            id = "f_cli_04",
            topic = NetTopic.CLI_TOOLS.key,
            titleBn = "ব্যান্ডউইথ-ডিলে প্রোডাক্ট (Bandwidth-Delay Product)",
            formulaEn = "BDP = Bandwidth (bps) * RTT (seconds)",
            exampleEn = "100 Mbps * 20 ms = 2,000,000 bits = 250 KB",
            explanationBn = "নেটওয়ার্ক পাইপে একসাথে আন-অ্যাকনলেজড অবস্থায় সর্বোচ্চ কত বিট থাকতে পারে এবং আদর্শ TCP উইন্ডো সাইজ নির্দেশ করে।",
            version = 1
        ),
        FormulaEntity(
            id = "f_tcp_01",
            topic = NetTopic.TCP_IP.key,
            titleBn = "শ্যানন ক্যাপাসিটি সূত্র (Shannon Channel Capacity)",
            formulaEn = "C = B * log2(1 + SNR)   (SNR in linear ratio, not dB)",
            exampleEn = "SNR_dB = 10*log10(SNR) | 30 dB => SNR = 1000",
            explanationBn = "নয়েজযুক্ত চ্যানেলে তাত্ত্বিক সর্বোচ্চ কত bps গতিতে এরর-ফ্রি ডেটা পাঠানো যাবে তা নির্ণয় করে।",
            version = 1
        ),
        FormulaEntity(
            id = "f_tcp_02",
            topic = NetTopic.TCP_IP.key,
            titleBn = "নাইকুইস্ট বিট রেট (Nyquist Noiseless Bit Rate)",
            formulaEn = "C = 2 * B * log2(L)   (B = Bandwidth Hz, L = Signal Levels)",
            exampleEn = "B = 3000 Hz, L = 8 => 2 * 3000 * 3 = 18,000 bps",
            explanationBn = "নয়েজমুক্ত চ্যানেলে সিগন্যাল লেভেল (L) বাড়িয়ে সর্বোচ্চ কত বিট রেট পাওয়া যাবে তা হিসাব করে।",
            version = 1
        ),
        FormulaEntity(
            id = "f_rt_01",
            topic = NetTopic.ROUTING.key,
            titleBn = "OSPF লিংক কস্ট সূত্র (OSPF Metric Cost)",
            formulaEn = "Cost = Reference Bandwidth / Interface Bandwidth",
            exampleEn = "Default Ref = 100 Mbps | FastEth(100M) = 1 | Eth(10M) = 10",
            explanationBn = "কম Cost-যুক্ত পথটিই OSPF সেরা পথ হিসেবে রাউটিং টেবিলে যুক্ত করে।",
            version = 1
        ),
        FormulaEntity(
            id = "f_rt_02",
            topic = NetTopic.ROUTING.key,
            titleBn = "প্রধান রাউটিং Administrative Distance তালিকা",
            formulaEn = "Connected:0 | Static:1 | eBGP:20 | EIGRP:90 | OSPF:110 | RIP:120 | iBGP:200",
            exampleEn = "Lower AD wins when two protocols learn the same prefix",
            explanationBn = "একই গন্তব্যের পথ একাধিক রাউটিং প্রোটোকল থেকে শিখলে রাউটার সবচেয়ে কম AD মানের উৎসকে বিশ্বাস করে।",
            version = 1
        ),
        FormulaEntity(
            id = "f_cli_05",
            topic = NetTopic.CLI_TOOLS.key,
            titleBn = "অত্যাবশ্যক Cisco ও Linux ট্রাবলশুটিং CLI কমান্ড",
            formulaEn = "ping | traceroute / tracert | nslookup / dig | arp -a | ss -tulnp | show ip route",
            exampleEn = "tcpdump -i eth0 port 443 | show running-config | show vlan brief",
            explanationBn = "ভাইভা এবং প্র্যাকটিক্যাল ল্যাব টেস্টে নেটওয়ার্ক সংযোগ, পোর্ট ও রাউটিং যাচাইয়ের জন্য সবচেয়ে ব্যবহৃত কমান্ড।",
            version = 1
        ),
        FormulaEntity(
            id = "f_port_01",
            topic = NetTopic.PROTOCOLS.key,
            titleBn = "সকল প্রধান Well-Known ও Core Protocol পোর্ট তালিকা",
            formulaEn = "FTP:20/21 | SSH/SFTP:22 | Telnet:23 | SMTP:25/465/587 | TACACS+:49 | DNS:53 | DHCP:67/68 | TFTP:69 | HTTP:80 | Kerberos:88/464 | POP3:110/995 | NTP:123 | RPC:135 | NetBIOS:137-139 | IMAP:143/993 | SNMP:161/162 | BGP:179 | LDAP:389/636 | HTTPS:443 | SMB:445",
            exampleEn = "IKE:500/4500 | Syslog:514/6514 | RIP:520 | IPP:631 | FTPS:989/990 | OpenVPN:1194 | RADIUS:1812/1813 | RDP:3389 | SIP:5060/5061 | WinRM:5985/5986 | WireGuard:51820",
            explanationBn = "ইন্টারভিউ ও ফায়ারওয়াল রুল লেখায় কোন প্রোটোকল কোন TCP/UDP পোর্টে চলে তা এক নজরে মনে রাখার পূর্ণাঙ্গ তালিকা।",
            version = 2
        ),
        FormulaEntity(
            id = "f_port_02",
            topic = NetTopic.PROTOCOLS.key,
            titleBn = "একাধিক পোর্ট ব্যবহারকারী প্রোটোকল — কখন ও কেন?",
            formulaEn = "FTP:21(Ctrl)/20(Data) | SMTP:25(Relay)/587(STARTTLS)/465(SMTPS) | DHCP:67(Srv)/68(Cli) | SNMP:161(Poll)/162(Trap) | POP3:110/995 | IMAP:143/993 | LDAP:389/636",
            exampleEn = "SMB:137-139(NetBIOS)/445(Direct) | IKE:500/4500(NAT-T) | Syslog:514(UDP)/6514(TLS) | RADIUS:1812(Auth)/1813(Acct) | MS-SQL:1433(DB)/1434(Browser) | SIP:5060(Plain)/5061(TLS)+RTP",
            explanationBn = "Control vs Data আলাদা রাখতে, Plaintext vs TLS এনক্রিপ্ট আলাদা করতে, Client vs Server/Poll vs Trap দিক আলাদা করতে বা NAT-T সাপোর্টে একাধিক পোর্ট হয়।",
            version = 2
        ),
        FormulaEntity(
            id = "f_port_03",
            topic = NetTopic.TCP_IP.key,
            titleBn = "TCP বনাম UDP পোর্ট রেঞ্জ ও IP Protocol নম্বর",
            formulaEn = "Ports (16-bit 0-65535): Well-Known (0-1023) | Registered (1024-49151) | Dynamic/Ephemeral (49152-65535)",
            exampleEn = "IP Protocol Numbers (Not Ports): ICMP=1 | IGMP=2 | TCP=6 | UDP=17 | GRE=47 | ESP=50 | AH=51 | EIGRP=88 | OSPF=89",
            explanationBn = "OSPF, EIGRP, ICMP, GRE, ESP, AH কোনো TCP/UDP পোর্ট ব্যবহার করে না—সরাসরি IP Header-এর Protocol ফিল্ড ব্যবহার করে।",
            version = 2
        ),
        FormulaEntity(
            id = "f_port_04",
            topic = NetTopic.PROTOCOLS.key,
            titleBn = "ডেটাবেস, রিমোট অ্যাক্সেস ও স্টোরেজ পোর্ট রেফারেন্স",
            formulaEn = "MySQL:3306 | PostgreSQL:5432 | MS SQL:1433/1434 | Oracle:1521 | Redis:6379 | MongoDB:27017 | MQTT:1883/8883",
            exampleEn = "RDP:3389(TCP/UDP) | VNC:5900+ | WinRM:5985/5986 | NFS:2049 | iSCSI:3260 | RTSP:554 | WHOIS:43",
            explanationBn = "অ্যাপ্লিকেশন ও ডেটাবেস সার্ভার ফায়ারওয়াল কনফিগারেশনের জন্য সর্বাধিক ব্যবহৃত Registered পোর্টসমূহ।",
            version = 2
        ),
        FormulaEntity(
            id = "f_ip_01",
            topic = NetTopic.SUBNETTING.key,
            titleBn = "IPv4 ক্লাস (A-E) ও বিশেষ সংরক্ষিত IP রেঞ্জ",
            formulaEn = "A:1-126(/8) | B:128-191(/16) | C:192-223(/24) | D:224-239(Multicast) | E:240-255(Exp)",
            exampleEn = "Private: 10/8, 172.16/12, 192.168/16 | Loopback: 127/8 | APIPA: 169.254/16 | CGNAT: 100.64/10 | Default: 0.0.0.0",
            explanationBn = "যেকোনো IP দেখামাত্রই ক্লাস, প্রাইভেট/পাবলিক, Loopback, APIPA ও CGNAT চেনার সম্পূর্ণ রেফারেন্স।",
            version = 2
        ),
        FormulaEntity(
            id = "f_phy_01",
            topic = NetTopic.PHYSICAL.key,
            titleBn = "T568B কালার কোড, কেবল গতি ও ফাইবার কানেক্টর",
            formulaEn = "T568B: WO, O, WG, Bl, WBl, G, WBr, Br | FastEth: Pins 1,2,3,6 | Gigabit: All 8 pins | Console: 9600 8N1",
            exampleEn = "Cat5e:1G/100m | Cat6:10G/55m | Cat6a:10G/100m | Connectors: LC(SFP), SC, ST, MPO | SFP(1G), SFP+(10G), QSFP28(100G)",
            explanationBn = "ক্রিম্পিং, পিনআউট, কেবল স্ট্যান্ডার্ড ও ফাইবার ট্রান্সসিভার মনে রাখার সারসংক্ষেপ।",
            version = 2
        ),
        FormulaEntity(
            id = "f_pr_01",
            topic = NetTopic.PROTOCOLS.key,
            titleBn = "DNS রেকর্ড টাইপ ও HTTP Status Code গাইড",
            formulaEn = "DNS: A(IPv4), AAAA(IPv6), CNAME(Alias), MX(Mail), PTR(Reverse), TXT(SPF/DKIM/DMARC), NS, SOA, SRV",
            exampleEn = "HTTP: 200 OK | 301/302 Redirect | 401 Unauth | 403 Forbidden | 404 Not Found | 500 Server | 502 Bad GW | 504 Timeout",
            explanationBn = "ওয়েব, ই-মেইল ও API ট্রাবলশুটিংয়ে প্রতিটি DNS রেকর্ড ও HTTP কোডের অর্থ।",
            version = 2
        ),
        FormulaEntity(
            id = "f_sec_01",
            topic = NetTopic.SECURITY.key,
            titleBn = "Layer 2 ও এন্টারপ্রাইজ নিরাপত্তা প্রতিরক্ষা তালিকা",
            formulaEn = "MAC Flood->Port Security | Rogue DHCP->DHCP Snooping | ARP Spoof->DAI | VLAN Hop->No DTP + Native VLAN",
            exampleEn = "CIA Triad | AES(Sym) vs RSA/ECC(Asym) vs SHA-256(Hash) | 802.1X+RADIUS | DMZ | Zero Trust | Full vs Split VPN",
            explanationBn = "অ্যাটাক ধরন অনুযায়ী কোন ডিফেন্স মেকানিজম ও এনক্রিপশন ব্যবহার করতে হয়।",
            version = 2
        ),
        FormulaEntity(
            id = "f_cli_06",
            topic = NetTopic.CLI_TOOLS.key,
            titleBn = "Windows, Linux ও Cisco পূর্ণাঙ্গ ট্রাবলশুটিং কমান্ড",
            formulaEn = "Win: ipconfig /all|/flushdns|/release|/renew, pathping, netstat -ano | Cisco: enable, conf t, wr, show mac address-table",
            exampleEn = "Linux: ip a, ip r, ss -tulnp, nc -zv, curl -Iv, dig +trace, mtr, tcpdump -i any -nn, iperf3 -c",
            explanationBn = "সব অপারেটিং সিস্টেমে প্র্যাকটিক্যাল নেটওয়ার্ক ও পোর্ট ডিবাগিং কমান্ডের সমন্বিত তালিকা।",
            version = 2
        )
    )
}
