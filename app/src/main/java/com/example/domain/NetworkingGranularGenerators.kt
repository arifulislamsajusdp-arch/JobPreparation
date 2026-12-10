package com.example.domain

import com.example.data.local.NetTopic
import com.example.data.local.QuestionEntity
import kotlin.random.Random

internal data class GranularConcept(
    val titleOrPrompt: String,
    val answerBn: String,
    val shortOption: String,
    val explanationBn: String,
    val formulaOrCli: String,
    val keywords: String,
    val tags: String
)

internal object NetworkingGranularGenerators {

    private fun buildFromCatalog(
        id: String,
        topicKey: String,
        difficultyKey: String,
        questionTypeKey: String,
        catalog: List<GranularConcept>,
        rng: Random
    ): QuestionEntity {
        val picked = catalog[rng.nextInt(catalog.size)]
        val distractors = catalog.filter { it != picked }.shuffled(rng).take(3).map { it.shortOption }
        val uniqueDistractors = distractors.filter { it != picked.shortOption && it.isNotBlank() }.distinct().take(3)
        val allOptions = (listOf(picked.shortOption) + uniqueDistractors).shuffled(rng)
        val correctIdx = allOptions.indexOf(picked.shortOption).coerceAtLeast(0)
        return QuestionEntity(
            id = id,
            topic = topicKey,
            questionType = questionTypeKey,
            difficulty = difficultyKey,
            questionBn = picked.titleOrPrompt,
            answerBn = picked.answerBn,
            explanationBn = picked.explanationBn,
            englishFormulaOrCli = picked.formulaOrCli,
            mcqOptionsJoined = allOptions.joinToString("||"),
            correctOptionIndex = correctIdx,
            keywordsEnOrBn = picked.keywords,
            tags = "Auto-Generated,${picked.tags}",
            version = 102
        )
    }

    fun generateSubnettingConcept(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val oct = rng.nextInt(1, 255)
        val catalog = listOf(
            GranularConcept(
                titleOrPrompt = "IPv4 Class A (1–126), Class B (128–191), Class C (192–223), Class D (224–239) ও Class E (240–255) কীভাবে চিনবেন? ১২৭ বাদ পড়ে কেন?",
                answerBn = "IPv4-এর প্রথম অকটেট দেখে ক্লাস বোঝা যায়: Class A (1-126, /8), Class B (128-191, /16), Class C (192-223, /24), Class D (224-239 Multicast), Class E (240-255 Experimental)। 127.0.0.0/8 পুরো ব্লকটি নিজ কম্পিউটারের TCP/IP স্ট্যাক ও Loopback টেস্টের (`127.0.0.1`) জন্য সংরক্ষিত বলে হোস্ট IP হিসেবে দেওয়া যায় না।",
                shortOption = "A:1-126(/8), B:128-191(/16), C:192-223(/24), D:224-239, E:240-255; 127/8 Loopback",
                explanationBn = "0.0.0.0 আনস্পেসিফায়েড/ডিফল্ট রুট এবং 255.255.255.255 হলো Limited Broadcast।",
                formulaOrCli = "Class A:1-126 | 127.0.0.1 Loopback | B:128-191 | C:192-223 | D:224-239 | E:240-255",
                keywords = "class a,class b,class c,class d,class e,127.0.0.1,loopback,ipv4,octet",
                tags = "IPv4 Classes,Loopback,Subnetting"
            ),
            GranularConcept(
                titleOrPrompt = "একটি পিসিতে IP `169.254.$oct.10` দেখালে বা ISP থেকে `100.64.$oct.5` পেলে এর অর্থ কী?",
                answerBn = "`169.254.0.0/16` হলো APIPA (Automatic Private IP Addressing / Link-Local)—পিসিটি DHCP সার্ভার না পেলে নিজে থেকেই এই IP নেয় (ফলে লোকাল LAN ছাড়া ইন্টারনেটে যেতে পারে না)। আর `100.64.0.0/10` হলো CGNAT (Carrier-Grade NAT, RFC 6598), যা ISP পাবলিক IPv4 সাশ্রয় করতে একাধিক গ্রাহকের মাঝে শেয়ার করে।",
                shortOption = "169.254/16 = APIPA (DHCP ফেইল), 100.64/10 = CGNAT (ISP শেয়ার্ড NAT)",
                explanationBn = "APIPA দেখলে বুঝবেন DHCP সার্ভার ডাউন বা কেবল/VLAN কনফিগারেশনে সমস্যা আছে।",
                formulaOrCli = "APIPA: 169.254.0.0/16 (DHCP Fail) | CGNAT: 100.64.0.0/10 (RFC 6598) | RFC1918: 10/8, 172.16/12, 192.168/16",
                keywords = "apipa,169.254,cgnat,100.64,dhcp,private ip,rfc1918",
                tags = "APIPA,CGNAT,Special IPv4"
            ),
            GranularConcept(
                titleOrPrompt = "Supernetting বা Route Summarization কেন ব্যবহার করা হয় এবং ২টি সংলগ্ন /24 (যেমন 10.10.0.0/24 ও 10.10.1.0/24)-এর সামারি রুট কী?",
                answerBn = "একাধিক ছোট নেটওয়ার্ককে একত্রিত করে একটি সংক্ষিপ্ত প্রিফিক্স তৈরি করাকে Supernetting / Route Summarization বলে, যা রাউটিং টেবিলের আকার ও CPU লোড কমায়। `10.10.0.0/24` ও `10.10.1.0/24`-এ প্রথম ২৩ বিট সমান (3য় অকটেটের ৭ বিট ম্যাচ), তাই সামারি রুট হলো `10.10.0.0/23` (`255.255.254.0`)।",
                shortOption = "10.10.0.0/23 (Mask 255.255.254.0) — রাউটিং টেবিল ছোট রাখে",
                explanationBn = "সর্বোচ্চ কমন বাইনারি বিট সংখ্যাই সামারি প্রিফিক্স নির্ধারণ করে।",
                formulaOrCli = "10.10.0.0/24 + 10.10.1.0/24 => Common 23 bits => 10.10.0.0/23",
                keywords = "supernetting,summarization,cidr,aggregation,routing table,/23",
                tags = "Supernetting,Route Summarization,CIDR"
            ),
            GranularConcept(
                titleOrPrompt = "Host ID, Network ID, Directed Broadcast ও Limited Broadcast (`255.255.255.255`)-এর মধ্যে পার্থক্য কী?",
                answerBn = "Network ID হলো সাবনেটের প্রথম ঠিকানা (সব হোস্ট বিট 0); Directed Broadcast হলো নির্দিষ্ট সাবনেটের শেষ ঠিকানা (সব হোস্ট বিট 1); Limited Broadcast (`255.255.255.255`) হলো নিজ LAN-এর সবাইকে পাঠানো ঠিকানা (যেমন DHCP Discover, রাউটার পার হয় না); আর এগুলোর মাঝখানের সব ঠিকানাই Usable Host ID।",
                shortOption = "Network ID (হোস্ট বিট 0), Directed Broadcast (হোস্ট বিট 1), Limited Broadcast (255.255.255.255)",
                explanationBn = "ভালোভাবে IP বরাদ্দে প্রথম (Network) ও শেষ (Broadcast) ঠিকানা কোনো ডিভাইসে বসানো যায় না।",
                formulaOrCli = "Net ID (Host=0) | Usable Hosts | Directed Bcast (Host=1) | Limited Bcast: 255.255.255.255",
                keywords = "network id,host id,broadcast,limited broadcast,255.255.255.255",
                tags = "IPv4 Basics,Broadcast,Network ID"
            )
        )
        return buildFromCatalog(id, NetTopic.SUBNETTING.key, difficultyKey, questionTypeKey, catalog, rng)
    }

    fun generateRoutingConcept(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val catalog = listOf(
            GranularConcept(
                titleOrPrompt = "Default Route (`0.0.0.0/0`), Floating Static Route এবং Longest Prefix Match (LPM)-এর নিয়ম কী?",
                answerBn = "রাউটারে একই গন্তব্যের জন্য একাধিক রুট থাকলে সবার আগে Longest Prefix Match দেখা হয় (যেমন `/28` সবসময় `/24`-এর আগে জিতবে, AD বা Metric যা-ই হোক)। টেবিলে মিল না পেলে ট্রাফিক Default Route (`0.0.0.0/0` বা `::/0`)-এ যায়। আর ব্যাকআপ লিংকের জন্য প্রাইমারির চেয়ে বেশি Administrative Distance দিয়ে কনফিগার করা স্ট্যাটিক রুটকে Floating Static Route বলে।",
                shortOption = "সবচেয়ে বড় প্রিফিক্স (/28) LPM-এ জেতে; 0.0.0.0/0 Default Route; বেশি AD দিয়ে Floating Static ব্যাকআপ",
                explanationBn = "অনেকে ভুল করে আগে AD দেখে—মনে রাখবেন Prefix Length আগে, তারপর AD, শেষে Metric!",
                formulaOrCli = "Order: Longest Prefix Match -> Lowest AD -> Lowest Metric | Default: 0.0.0.0/0",
                keywords = "default route,0.0.0.0/0,longest prefix match,lpm,floating static,ad,metric",
                tags = "Default Route,LPM,Floating Static,Routing"
            ),
            GranularConcept(
                titleOrPrompt = "OSPF-এর ৭টি Neighbor State, Router ID নির্বাচনের ক্রম এবং Hello/Dead টাইমার কত?",
                answerBn = "OSPF ৭টি স্টেট: `Down -> Init -> 2-Way (DR/BDR নির্বাচন) -> ExStart -> Exchange -> Loading -> Full`। Router ID নির্বাচনের ক্রম: ম্যানুয়াল `router-id` -> সর্বোচ্চ Loopback IP -> সর্বোচ্চ Active Physical IP। ইথারনেটে ডিফল্ট Hello = 10s ও Dead = 40s (দুপাশে সমান না হলে প্রতিবেশি হয় না)। নন-ব্যাকবোন এরিয়া অবশ্যই Area 0-এর সাথে ABR দিয়ে যুক্ত থাকবে।",
                shortOption = "Down->Init->2-Way->ExStart->Exchange->Loading->Full | Hello=10s/Dead=40s | RID: Manual>Loopback>IP",
                explanationBn = "OSPF-এ ২ রাউটারে Area ID, Subnet Mask, Hello/Dead ও Authentication মিলতে হয়।",
                formulaOrCli = "OSPF: Down->Init->2-Way->ExStart->Exchange->Loading->Full | Hello:10s, Dead:40s | Area 0 Backbone",
                keywords = "ospf,states,router id,area 0,abr,asbr,hello,dead,10s,40s,lsa,2-way,full",
                tags = "OSPF,States,Router ID,Timers"
            ),
            GranularConcept(
                titleOrPrompt = "RIP-এ Split Horizon, Route Poisoning, Hold-Down Timer কী এবং Max Hop 15 কেন?",
                answerBn = "RIP (UDP 520, প্রতি ৩০ সেকেন্ডে আপডেট) Distance Vector প্রোটোকল, যার সর্বোচ্চ Hop Count 15 (16 = Unreachable)। লুপ ঠেকাতে Split Horizon (যে পোর্ট দিয়ে রুট শিখেছে সেদিকেই ফেরত দেয় না), Route Poisoning (ডাউন রুটকে Metric=16 ঘোষণা) ও Hold-Down Timer ব্যবহৃত হয়।",
                shortOption = "Max Hop 15 (16 Unreachable); Split Horizon ও Route Poisoning দিয়ে লুপ ঠেকায়",
                explanationBn = "RIPv1 Classful, আর RIPv2 Classless (VLSM ও Multicast 224.0.0.9 সমর্থন করে)।",
                formulaOrCli = "RIP: UDP 520, Max Hop=15 (16=Inf) | Loop Prevention: Split Horizon + Poison Reverse",
                keywords = "rip,split horizon,route poisoning,hold-down,max hop,15,16,udp 520,loop",
                tags = "RIP,Split Horizon,Routing Loop"
            ),
            GranularConcept(
                titleOrPrompt = "eBGP vs iBGP-এর পার্থক্য ও BGP Best Path Attributes (Weight, Local Preference, AS-Path, MED) কী?",
                answerBn = "ভিন্ন AS-এর মধ্যে eBGP (AD 20, TTL 1) এবং একই AS-এর ভেতরে iBGP (AD 200, TTL 255; Full Mesh বা Route Reflector লাগে)। BGP-তে পথ বাছাইয়ের ক্রম: সর্বোচ্চ Weight (লোকাল রাউটার) -> সর্বোচ্চ Local Preference (পুরো AS থেকে বের হওয়ার পথ) -> ক্ষুদ্রতম AS-Path -> Origin -> সর্বনিম্ন MED।",
                shortOption = "eBGP (AD 20, TTL 1) vs iBGP (AD 200, RR); Best: Weight(High)->Local Pref(High)->AS-Path(Short)->MED(Low)",
                explanationBn = "পাবলিক BGP চলে TCP Port 179-এ; প্রাইভেট ASN রেঞ্জ হলো 64512–65534।",
                formulaOrCli = "BGP(TCP 179): eBGP AD=20 | iBGP AD=200 | Weight > Local_Pref > AS_Path > MED",
                keywords = "bgp,ebgp,ibgp,weight,local preference,as-path,med,route reflector,179,asn",
                tags = "BGP,Path Attributes,Route Reflector"
            ),
            GranularConcept(
                titleOrPrompt = "HSRP, VRRP ও GLBP (FHRP)-এর কাজ কী? EIGRP-তে Successor ও Feasible Successor কী?",
                answerBn = "FHRP (HSRP Cisco UDP 1985, VRRP ওপেন স্ট্যান্ডার্ড Proto 112, GLBP লোড ব্যালেন্সিং) একাধিক রাউটারের জন্য একটি Virtual Gateway IP দেয় যেন প্রাইমারি ডাউন হলেও ডিফল্ট গেটওয়ে চালু থাকে। আর EIGRP-তে সেরা পথ হলো Successor এবং লুপ-মুক্ত প্রস্তুত ব্যাকআপ পথ (Reported Distance < Feasible Distance শর্তে) হলো Feasible Successor।",
                shortOption = "FHRP (HSRP/VRRP/GLBP) Virtual Gateway দেয়; EIGRP Successor (সেরা) ও Feasible Successor (ব্যাকআপ)",
                explanationBn = "MPLS নেটওয়ার্কে রাউটার IP-র বদলে ছোট লেবেল (Push/Swap/Pop, LDP Port 646) দেখে দ্রুত প্যাকেট ফরোয়ার্ড করে।",
                formulaOrCli = "FHRP: HSRP(Cisco) | VRRP(Open) | GLBP(Load Balance) || EIGRP DUAL: RD < FD -> Feasible Successor",
                keywords = "hsrp,vrrp,glbp,fhrp,eigrp,successor,feasible successor,mpls,ldp",
                tags = "FHRP,HSRP,VRRP,EIGRP,MPLS"
            )
        )
        return buildFromCatalog(id, NetTopic.ROUTING.key, difficultyKey, questionTypeKey, catalog, rng)
    }

    fun generateProtocolMechanicsQuestion(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val catalog = listOf(
            GranularConcept(
                titleOrPrompt = "Gratuitous ARP (GARP), Proxy ARP এবং DHCP Relay (`ip helper-address`) কখন ও কেন ব্যবহার করা হয়?",
                answerBn = "GARP হলো নিজেরই IP-এর জন্য ARP ব্রডকাস্ট করা—এটি Duplicate IP Conflict চেক এবং ফেইলওভারের পর সুইচের MAC টেবিল আপডেট করে। Proxy ARP ভিন্ন সাবনেটের হয়ে রাউটারকে ARP উত্তর দিতে দেয়। আর DHCP Discover ব্রডকাস্ট রাউটার পার হয় না বলে ভিন্ন VLAN-এ সেন্ট্রাল DHCP পেতে রাউটারে `ip helper-address <DHCP_IP>` (DHCP Relay) দিতে হয়।",
                shortOption = "GARP (IP Conflict/Failover), Proxy ARP (Router proxy reply), DHCP Relay (`ip helper-address`)",
                explanationBn = "DHCP ক্লায়েন্ট Lease Time-এর ৫০% (T1)-এ Unicasted Renew এবং ৮৭.৫% (T2)-এ Broadcast Rebind করে।",
                formulaOrCli = "GARP (Conflict Check) | Proxy ARP | DHCP Relay: ip helper-address | Lease: T1(50%), T2(87.5%)",
                keywords = "garp,gratuitous arp,proxy arp,dhcp relay,ip helper-address,lease,t1,t2,dora",
                tags = "ARP,GARP,DHCP Relay,Protocols"
            ),
            GranularConcept(
                titleOrPrompt = "DNS Recursive vs Iterative Query এবং A, AAAA, CNAME, MX, PTR, TXT (SPF/DKIM/DMARC), SRV রেকর্ডের কাজ কী?",
                answerBn = "পিসি Local Resolver-কে Recursive Query দেয়; Resolver Root->TLD->Authoritative সার্ভারকে Iterative Query করে। রেকর্ড: `A` (IPv4), `AAAA` (IPv6), `CNAME` (Alias), `MX` (Mail Server), `PTR` (Reverse DNS: IP->Domain), `TXT` (SPF/DKIM/DMARC), `SOA` (জোন কর্তৃপক্ষ), `SRV` (সার্ভিস ও পোর্ট)। প্রথমে `/etc/hosts` ও লোকাল DNS ক্যাশ চেক হয়।",
                shortOption = "Recursive (ক্লায়েন্ট->Resolver) vs Iterative (Resolver->Root/TLD/Auth); PTR=Reverse, MX=Mail, TXT=SPF/DKIM",
                explanationBn = "ই-মেইল অথেনটিকেশনে SPF, DKIM ও DMARC রেকর্ড না থাকলে মেইল স্প্যাম ফোল্ডারে যায় বা ব্লক হয়।",
                formulaOrCli = "hosts -> Cache -> Recursive -> Root/TLD/Auth (Iterative) | A, AAAA, CNAME, MX, PTR, TXT, NS, SOA, SRV",
                keywords = "dns,recursive,iterative,a,aaaa,cname,mx,ptr,txt,spf,dkim,dmarc,soa,srv,hosts,ttl",
                tags = "DNS,DNS Records,Recursive,Iterative"
            ),
            GranularConcept(
                titleOrPrompt = "HTTP মেথড (GET/POST/PUT/PATCH/DELETE) এবং Status Code `401 vs 403`, `404`, `500`, `502 vs 504`-এর পার্থক্য কী?",
                answerBn = "মেথড: GET (পড়া), POST (তৈরি), PUT (সম্পূর্ণ আপডেট), PATCH (আংশিক আপডেট), DELETE (মোছা)। Status Code: `200` OK, `301/302` Redirect, `400` Bad Request, `401` Unauthorized (লগইন/টোকেন নেই), `403` Forbidden (লগইন আছে কিন্তু পারমিশন নেই), `404` Not Found, `500` Server Error, `502` Bad Gateway (ব্যাকএন্ড খারাপ/ডাউন রেসপন্স), `504` Gateway Timeout (ব্যাকএন্ড উত্তর দিতে দেরি)।",
                shortOption = "401 লগইন নেই, 403 অনুমতি নেই, 404 পাওয়া যায়নি, 502 Bad Gateway, 504 Gateway Timeout",
                explanationBn = "2xx=Success, 3xx=Redirect, 4xx=Client Error, 5xx=Server/Gateway Error।",
                formulaOrCli = "200 OK | 301/302 Redir | 401 No Auth vs 403 Forbidden | 404 Not Found | 502 Bad GW | 504 Timeout",
                keywords = "http,status code,200,301,401,403,404,500,502,503,504,get,post,put,patch,delete",
                tags = "HTTP Methods,HTTP Status Codes"
            ),
            GranularConcept(
                titleOrPrompt = "NAT-এর ৪টি ঠিকানা (Inside Local, Inside Global, Outside Local, Outside Global) ও Hairpin NAT কী?",
                answerBn = "Inside Local = নিজ LAN-এর প্রাইভেট IP (যেমন `192.168.1.10`); Inside Global = রাউটার রূপান্তর করার পর ISP পাবলিক IP; Outside Global = রিমোট ইন্টারনেট সার্ভারের আসল পাবলিক IP। আর একই LAN-এর ভেতরের ইউজার পাবলিক IP/ডোমেইন দিয়ে নিজ LAN-এরই পোর্ট-ফরওয়ার্ড করা সার্ভার অ্যাক্সেস করলে তাকে Hairpin NAT (NAT Loopback) বলে।",
                shortOption = "Inside Local (LAN প্রাইভেট IP) -> Inside Global (পাবলিক IP); ভেতর থেকে নিজ পাবলিক IP অ্যাক্সেস = Hairpin NAT",
                explanationBn = "ডায়নামিক পোর্ট-ভিত্তিক PAT (NAT Overload) এক পাবলিক IP-তে ৬৫,০০০-এর বেশি সেশন ম্যাপ করতে পারে।",
                formulaOrCli = "Inside Local(Private) <-> Inside Global(Public) | Outside Global(Remote Server) | Hairpin NAT",
                keywords = "nat,inside local,inside global,outside global,hairpin nat,pat,port forwarding,dnat",
                tags = "NAT,PAT,Hairpin NAT"
            )
        )
        return buildFromCatalog(id, NetTopic.PROTOCOLS.key, difficultyKey, questionTypeKey, catalog, rng)
    }

    fun generatePhysicalConcept(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val catalog = listOf(
            GranularConcept(
                titleOrPrompt = "MAC Address কয় বিটের হয়? OUI, NIC ID, BIA এবং Broadcast MAC (`FF:FF:FF:FF:FF:FF`) বলতে কী বোঝায়?",
                answerBn = "MAC Address হলো ৪৮-বিট (৬ বাইট / ১২ হেক্স অঙ্ক) ফিজিক্যাল ঠিকানা: প্রথম ২৪ বিট OUI (নির্মাতার কোড) ও শেষ ২৪ বিট ডিভাইস আইডি। ROM-এ সেট থাকে বলে একে BIA (Burned-In Address) বলে; আর সব বিট 1 (`FF:FF:FF:FF:FF:FF`) হলো Layer 2 Broadcast MAC।",
                shortOption = "৪৮-বিট (৬ বাইট): ২৪-বিট OUI + ২৪-বিট ডিভাইস আইডি (BIA); Broadcast: FF:FF:FF:FF:FF:FF",
                explanationBn = "Ethernet-এ `01:00:5E:...` দিয়ে শুরু হওয়া MAC হলো IPv4 Multicast MAC।",
                formulaOrCli = "MAC = 48-bit (24b OUI + 24b NIC) | BIA | Broadcast MAC = FF:FF:FF:FF:FF:FF",
                keywords = "mac,address,48,oui,bia,nic,broadcast,ff:ff:ff:ff:ff:ff",
                tags = "MAC Address,OUI,Physical"
            ),
            GranularConcept(
                titleOrPrompt = "RJ45 বনাম RJ11, T568B পিনআউট ও কেবল ক্যাটাগরি (Cat5e, Cat6, Cat6a, Cat8, UTP vs STP, Plenum) সম্পর্কে বলুন।",
                answerBn = "RJ45 (8P8C) ইথারনেট ও RJ11 টেলিফোনে লাগে। T568B ক্রম: WO, O, WG, Bl, WBl, G, WBr, Br; FastEth পিন ১,২,৩,৬ ও Gigabit সব ৮ পিন ব্যবহার করে। Cat5e (1G/100m), Cat6 (10G/55m), Cat6a (10G/100m), Cat8 (40G/30m)। নয়েজযুক্ত স্থানে STP/FTP ও ফলস সিলিংয়ে অগ্নিনিরাপদ Plenum (CMP) কেবল লাগে।",
                shortOption = "T568B (WO,O,WG,Bl,WBl,G,WBr,Br); Cat6a 10G/100m; EMI-তে STP ও সিলিংয়ে Plenum (CMP)",
                explanationBn = "ইথারনেট কপার কেবলের সর্বোচ্চ দৈর্ঘ্য ১০০ মিটার (৩২৮ ফুট)।",
                formulaOrCli = "T568B: WO-O-WG-Bl-WBl-G-WBr-Br | 100Mbps(1,2,3,6) | 1G(All 8) | Cat6a:10G/100m | CMP Plenum",
                keywords = "rj45,rj11,t568a,t568b,cat5e,cat6,cat6a,cat8,utp,stp,ftp,plenum,riser,pinout",
                tags = "RJ45,T568B,Cabling,UTP,STP"
            ),
            GranularConcept(
                titleOrPrompt = "ফাইবার কানেক্টর (LC, SC, ST, MPO), ট্রান্সসিভার (SFP, SFP+, QSFP28) ও Rollover Console কেবলের কাজ কী?",
                answerBn = "LC (ছোট SFP-তে প্রচলিত), SC (স্কয়ার পুশ-পুল), ST (টুইস্ট লক), MPO (12/24 ফাইবার 40G/100G-তে)। মডিউল: SFP (1G), SFP+ (10G), SFP28 (25G), QSFP+ (40G), QSFP28 (100G)। Rollover (Console) কেবল PC থেকে রাউটার/সুইচের কনসোলে 9600 bps (8N1)-এ প্রথম CLI কনফিগের জন্য লাগে।",
                shortOption = "LC (SFP 1G/SFP+ 10G), SC, ST, MPO (QSFP28 100G); Rollover Console 9600 8N1",
                explanationBn = "Duplex ফাইবারে Tx ও Rx দুটি আলাদা কোর থাকে; লিংক ডাউন হলে ফাইবার পোলারিটি (Tx/Rx সোয়াপ) চেক করতে হয়।",
                formulaOrCli = "LC/SC/ST/MPO | SFP(1G), SFP+(10G), QSFP28(100G) | Rollover Console: 9600 baud 8N1",
                keywords = "lc,sc,st,mpo,sfp,sfp+,qsfp,rollover,console,9600,fiber,transceiver",
                tags = "Fiber Connectors,SFP,Console Cable"
            ),
            GranularConcept(
                titleOrPrompt = "Simplex, Half-Duplex, Full-Duplex এবং CSMA/CD বনাম CSMA/CA, ও টপোলজি (Full Mesh n(n-1)/2, Spine-Leaf) কী?",
                answerBn = "Simplex=একমুখী, Half-Duplex=একবারে একদিকে (Hub/Collision), Full-Duplex=একসাথে দুদিকে (Switch)। CSMA/CD তারযুক্ত ইথারনেটে কলিশন শনাক্ত করে, আর CSMA/CA Wi-Fi-তে কলিশন এড়ায় (RTS/CTS)। Full Mesh-এ `n(n-1)/2` লিংক লাগে, আর আধুনিক ডাটা সেন্টারে Spine-Leaf টপোলজি চলে।",
                shortOption = "Full-Duplex দুদিকেই একসাথে; Ethernet CSMA/CD vs Wi-Fi CSMA/CA; Full Mesh n(n-1)/2 ও Spine-Leaf",
                explanationBn = "দুপাশের ডিভাইসে একপ্রান্ত Half ও অন্যপ্রান্ত Full-Duplex থাকলে Duplex Mismatch হয়ে ভয়ানক স্পিড ড্রপ হয়।",
                formulaOrCli = "Half vs Full Duplex | CSMA/CD (Ethernet) vs CSMA/CA (Wi-Fi) | Mesh Links: n(n-1)/2 | Spine-Leaf",
                keywords = "simplex,half-duplex,full-duplex,csma/cd,csma/ca,topology,mesh,star,spine-leaf,duplex mismatch",
                tags = "Duplex,CSMA,Topology"
            )
        )
        return buildFromCatalog(id, NetTopic.PHYSICAL.key, difficultyKey, questionTypeKey, catalog, rng)
    }

    fun generateOsiConcept(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val catalog = listOf(
            GranularConcept(
                titleOrPrompt = "Ethernet Frame-এর সাইজ (Min 64B, Max 1518B/1522B, Jumbo 9000B), EtherType ও FCS ট্রেইলারের কাজ কী?",
                answerBn = "Ethernet Frame-এ Preamble/SFD (8B), Dest MAC (6B), Src MAC (6B), EtherType (2B: `0x0800` IPv4, `0x0806` ARP, `0x86DD` IPv6), Payload (46–1500B) এবং শেষে FCS/CRC-32 (4B—এরর ডিটেকশন)। মিনিমাম সাইজ 64B (কম হলে Runt), ম্যাক্সিমাম 1518B (802.1Q সহ 1522B) এবং Jumbo Frame 9000B।",
                shortOption = "Min 64B, Max 1518B (VLAN সহ 1522B), Jumbo 9000B; শেষে 4B FCS এরর ধরে",
                explanationBn = "ডাটা লিংক লেয়ারের দুটি সাব-লেয়ার: LLC (ওপরের লেয়ারের সাথে সংযোগ) ও MAC (ফিজিক্যাল অ্যাড্রেসিং ও মিডিয়া অ্যাক্সেস)।",
                formulaOrCli = "Frame: MACs(12B)+Type(2B)+Data(46-1500B)+FCS(4B) | Min=64B | Max=1518B(1522B) | Jumbo=9000B",
                keywords = "ethernet frame,64,1518,1522,jumbo,9000,fcs,crc,ethertype,llc,mac,runt",
                tags = "Ethernet Frame,FCS,Layer 2"
            ),
            GranularConcept(
                titleOrPrompt = "Unicast, Broadcast, Multicast ও Anycast কী এবং কোনটি IPv6-এ নেই? 100 Mbps লাইনে ডাউনলোড MB/s কত?",
                answerBn = "Unicast (1:1), Broadcast (1:All—শুধু IPv4-এ আছে, IPv6-এ নেই), Multicast (1:Group—224/4), Anycast (1:Nearest—CDN `1.1.1.1`)। আর 1 Byte = 8 bits হওয়ায় 100 Mbps ইন্টারনেটে তাত্ত্বিক ডাউনলোড স্পিড `100 / 8 = 12.5 MB/s` (বাস্তবে ~11–12 MB/s)।",
                shortOption = "IPv6-এ Broadcast নেই (Anycast=1:Nearest); 1 Byte=8 bits তাই 100 Mbps = 12.5 MB/s",
                explanationBn = "ছোট `b` = bit, বড় `B` = Byte—ইন্টারভিউ ও ফাইল ট্রান্সফার স্পিড হিসাবে এটি খুব গুরুত্বপূর্ণ।",
                formulaOrCli = "Unicast | Broadcast(No IPv6) | Multicast | Anycast(Nearest) || MB/s = Mbps / 8",
                keywords = "unicast,broadcast,multicast,anycast,mbps,mb/s,byte,bit,12.5,ipv6",
                tags = "Unicast,Broadcast,Anycast,Mbps vs MBps"
            ),
            GranularConcept(
                titleOrPrompt = "Repeater, Bridge, Switch, Router, Modem, Access Point, Gateway ও Store-and-Forward vs Cut-Through-এর পার্থক্য কী?",
                answerBn = "Repeater/Hub (L1), Bridge/Switch/AP (L2 MAC), Router (L3 IP), Modem (অ্যানালগ/ফাইবার সিগন্যাল ডিজিটাল করে), Gateway (ভিন্ন প্রোটোকল/বহির্গমনের দ্বার)। সুইচে Store-and-Forward পুরো ফ্রেমের FCS চেক করে পাঠায়, আর Cut-Through প্রথম ৬-বাইট Dest MAC পড়েই দ্রুত ফরোয়ার্ড করে।",
                shortOption = "L1 Hub/Repeater, L2 Bridge/Switch/AP, L3 Router, Modem মডুলেশন; Store-and-Forward FCS চেক করে",
                explanationBn = "Packet Switching ইন্টারনেটে ব্যবহৃত হয় (শেয়ার্ড পথ), আর Circuit Switching ডেডিকেটেড ফিজিক্যাল পথ নেয়।",
                formulaOrCli = "L1:Hub | L2:Bridge/Switch/AP | L3:Router | Modem | Store-and-Forward(FCS) vs Cut-Through(Fast)",
                keywords = "repeater,bridge,switch,router,modem,access point,gateway,store and forward,cut-through,circuit,packet",
                tags = "Network Devices,Switching Methods"
            )
        )
        return buildFromCatalog(id, NetTopic.OSI.key, difficultyKey, questionTypeKey, catalog, rng)
    }

    fun generateSwitchingConcept(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val catalog = listOf(
            GranularConcept(
                titleOrPrompt = "Switch-এর CAM (MAC Address) Table কীভাবে কাজ করে? Learning, Forwarding, Unknown Unicast Flooding ও Filtering কী?",
                answerBn = "সুইচ ফ্রেম পেলে প্রথমে Source MAC + Port + VLAN নিজের CAM টেবিলে সেভ করে (Learning, Aging Time 300s)। এরপর Dest MAC টেবিলে থাকলে শুধু ওই পোর্টে পাঠায় (Forwarding); না থাকলে বা Broadcast হলে ইনকামিং পোর্ট বাদে বাকি সব পোর্টে পাঠায় (Flooding); আর Dest ও Source একই পোর্টে হলে ড্রপ করে (Filtering)।",
                shortOption = "Source MAC দিয়ে CAM-এ Learning (300s), Unknown Dest MAC হলে একই VLAN-এ Flooding",
                explanationBn = "VLAN হলো Broadcast Domain আলাদা করার উপায়, আর সুইচের প্রতিটি পোর্ট একটি আলাদা Collision Domain।",
                formulaOrCli = "CAM Table: Learn(Src MAC, 300s) -> Forward(Known Dst) | Flood(Unknown/Bcast) | Filter(Same Port)",
                keywords = "cam table,mac address table,learning,flooding,forwarding,filtering,unknown unicast,300",
                tags = "CAM Table,MAC Learning,Switching"
            ),
            GranularConcept(
                titleOrPrompt = "Native VLAN (Mismatch হলে কী হয়?), Voice VLAN, Normal/Extended VLAN এবং CDP vs LLDP-এর পার্থক্য কী?",
                answerBn = "802.1Q Trunk-এ যে VLAN-টি Untagged যায় তা হলো Native VLAN (ডিফল্ট 1—নিরাপত্তার জন্য বদলানো উচিত; দুপাশে অমিল হলে VLAN লিক হয়)। Voice VLAN একই পোর্টে IP Phone (Tagged) ও PC (Untagged) চালায়। VLAN 1-1005 Normal ও 1006-4094 Extended। CDP শুধু Cisco ডিভাইস খোঁজে, আর LLDP (802.1AB) হলো ভেন্ডর-নিরপেক্ষ ওপেন স্ট্যান্ডার্ড।",
                shortOption = "Native VLAN ট্রাঙ্কে Untagged যায় (অমিল=লিক); CDP Cisco-only ও LLDP (802.1AB) ওপেন স্ট্যান্ডার্ড",
                explanationBn = "VTP (VLAN Trunking Protocol) বড় নেটওয়ার্কে বেশি Revision Number থাকলে পুরো VLAN টেবিল মুছে বিপদ ঘটাতে পারে—তাই Transparent মোড বা VTP off ভালো।",
                formulaOrCli = "Native VLAN = Untagged 802.1Q | Normal(1-1005), Ext(1006-4094) | CDP(Cisco) vs LLDP(IEEE 802.1AB)",
                keywords = "native vlan,voice vlan,cdp,lldp,802.1ab,vtp,dtp,untagged,mismatch",
                tags = "Native VLAN,Voice VLAN,CDP,LLDP"
            ),
            GranularConcept(
                titleOrPrompt = "STP Port States vs RSTP (802.1w), PortFast, BPDU Guard, Root Guard ও LACP EtherChannel (802.3ad) কী?",
                answerBn = "ক্লাসিক STP (30-50s): Blocking->Listening->Learning->Forwarding। RSTP 802.1w (1-2s): Discarding->Learning->Forwarding। PortFast ইউজার পোর্টকে ৩০s অপেক্ষা ছাড়া তৎক্ষণাৎ চালু করে; BPDU Guard PortFast পোর্টে সুইচ লাগালে পোর্ট ব্লক (`err-disabled`) করে; Root Guard অবৈধ Root Bridge ঠেকায়। EtherChannel/LACP (802.3ad) একাধিক লিংককে এক লজিক্যাল লিংকে যুক্ত করে।",
                shortOption = "RSTP(1-2s: Discard/Learn/Forward), PortFast(দ্রুত চালু)+BPDU Guard(লুপ ঠেকায়), LACP 802.3ad",
                explanationBn = "PAgP হলো Cisco প্রোপ্রাইটারি EtherChannel, আর LACP হলো ইন্ডাস্ট্রি স্ট্যান্ডার্ড।",
                formulaOrCli = "STP(30-50s) vs RSTP 802.1w(1-2s) | PortFast + BPDU Guard | Root Guard | LACP (802.3ad)",
                keywords = "stp,rstp,802.1w,portfast,bpdu guard,root guard,lacp,etherchannel,802.3ad,pagp,bpdu",
                tags = "STP,RSTP,PortFast,BPDU Guard,LACP"
            )
        )
        return buildFromCatalog(id, NetTopic.SWITCHING.key, difficultyKey, questionTypeKey, catalog, rng)
    }

    fun generateSecurityConcept(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val catalog = listOf(
            GranularConcept(
                titleOrPrompt = "CIA Triad, Symmetric (AES) vs Asymmetric (RSA/ECC), Hashing (SHA-256), Digital Signature ও PKI কী?",
                answerBn = "CIA = Confidentiality, Integrity, Availability। Symmetric (AES-256) এক Key দিয়ে দ্রুত বাল্ক ডেটা এনক্রিপ্ট করে; Asymmetric (RSA/ECC) Public ও Private দুই Key ব্যবহার করে (Key Exchange ও Digital Signature); Hashing (SHA-256) একমুখী (Integrity চেক; MD5/SHA-1 ভাঙা হয়ে গেছে)। PKI ও X.509 সার্টিফিকেট (CA স্বাক্ষরিত) সার্ভারের পরিচয় প্রমাণ করে।",
                shortOption = "CIA Triad; AES(১ Key), RSA/ECC(২ Key), SHA-256(একমুখী হ্যাশ); Private Key-তে Digital Signature",
                explanationBn = "ECDHE ব্যবহার করলে Forward Secrecy (PFS) মেলে—অর্থাৎ ভবিষ্যতে সার্ভারের Private Key ফাঁস হলেও পুরোনো সেশন ডিক্রিপ্ট হয় না।",
                formulaOrCli = "CIA | AES(Symmetric) | RSA/ECC(Asymmetric) | SHA-256(Hash) | PKI X.509 | ECDHE(PFS)",
                keywords = "cia,confidentiality,integrity,availability,aes,rsa,ecc,sha-256,md5,pki,x509,digital signature,pfs",
                tags = "CIA Triad,Cryptography,PKI"
            ),
            GranularConcept(
                titleOrPrompt = "MAC Flooding (Port Security), Rogue DHCP (DHCP Snooping), ARP Spoofing (DAI) ও VLAN Hopping কীভাবে ঠেকাবেন?",
                answerBn = "MAC Flooding ঠেকাতে Switch Port Security (Sticky MAC ও Max Limit), Rogue DHCP ঠেকাতে DHCP Snooping (ট্রাঙ্ক পোর্ট `trust`, ইউজার পোর্ট `untrusted`), ARP Spoofing / MITM ঠেকাতে DAI (Dynamic ARP Inspection—Snooping টেবিল যাচাই করে), এবং VLAN Hopping ঠেকাতে DTP বন্ধ (`nonegotiate`) ও Native VLAN বদলানো হয়।",
                shortOption = "Port Security (MAC Flood), DHCP Snooping (Rogue DHCP), DAI (ARP Spoof), No DTP (VLAN Hop)",
                explanationBn = "ইউজার পোর্টে Port Security + DHCP Snooping + DAI একসাথে রাখলে LAN প্রায় শতভাগ সুরক্ষিত থাকে।",
                formulaOrCli = "MAC Flood->Port Security | Rogue DHCP->DHCP Snooping | ARP Spoof->DAI | VLAN Hop->nonegotiate",
                keywords = "port security,sticky,dhcp snooping,dai,dynamic arp inspection,mac flood,arp spoofing,mitm,vlan hopping",
                tags = "Layer 2 Security,DAI,DHCP Snooping,Port Security"
            ),
            GranularConcept(
                titleOrPrompt = "DMZ, Bastion Host, Zero Trust, 802.1X NAC, SIEM বনাম SOAR ও Full বনাম Split Tunnel VPN-এর পার্থক্য কী?",
                answerBn = "DMZ পাবলিক-ফেসিং সার্ভারকে ইন্টারনাল LAN থেকে বিচ্ছিন্ন রাখে; Zero Trust 'Never Trust, Always Verify' মেনে প্রতিবার যাচাই করে; 802.1X পোর্টে যুক্ত হওয়ার আগে RADIUS দিয়ে ডিভাইস যাচাই করে; Full Tunnel VPN সব ট্রাফিক অফিসে পাঠায়, আর Split Tunnel শুধু অফিস ট্রাফিক VPN-এ নিয়ে সাধারণ ইন্টারনেট সরাসরি দেয়।",
                shortOption = "DMZ পাবলিক সার্ভার আলাদা রাখে; Zero Trust প্রতিবার যাচাই; 802.1X+RADIUS; Full vs Split Tunnel VPN",
                explanationBn = "SIEM (যেমন Splunk/ELK) লগ সংগ্রহ ও অ্যালার্ট করে, আর SOAR অটোমেটেড রেসপন্স প্লেবুক চালায়।",
                formulaOrCli = "DMZ | Zero Trust | 802.1X(Supplicant-Switch-RADIUS) | Full vs Split VPN | SIEM vs SOAR",
                keywords = "dmz,bastion,zero trust,802.1x,nac,siem,soar,split tunnel,full tunnel,waf,honeypot",
                tags = "DMZ,Zero Trust,802.1X,VPN"
            )
        )
        return buildFromCatalog(id, NetTopic.SECURITY.key, difficultyKey, questionTypeKey, catalog, rng)
    }

    fun generateCloudSdnConcept(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val catalog = listOf(
            GranularConcept(
                titleOrPrompt = "Wi-Fi স্ট্যান্ডার্ড (Wi-Fi 4/5/6/6E/7), SSID বনাম BSSID, WEP/WPA2/WPA3 ও CAPWAP পোর্ট কত?",
                answerBn = "802.11n (Wi-Fi 4), 802.11ac (Wi-Fi 5, 5 GHz MU-MIMO), 802.11ax (Wi-Fi 6 ও 6 GHz-যুক্ত 6E—OFDMA), 802.11be (Wi-Fi 7)। SSID হলো ওয়াই-ফাই নেটওয়ার্কের নাম, আর BSSID হলো AP রেডিওর MAC ঠিকানা। WPA2-এ AES-CCMP ও WPA3-তে SAE এনক্রিপশন থাকে। কেন্দ্রীয় কন্ট্রোলার WLC ও AP-র মাঝে CAPWAP (UDP 5246 Control / 5247 Data) চলে।",
                shortOption = "11ac=Wi-Fi 5, 11ax=Wi-Fi 6(OFDMA), SSID(নাম) vs BSSID(AP MAC), WPA3-SAE, CAPWAP UDP 5246/5247",
                explanationBn = "Evil Twin অ্যাটাকে হ্যাকার একই SSID-তে ভুয়া AP বসিয়ে ইউজারের কানেকশন হাইজ্যাক করে।",
                formulaOrCli = "Wi-Fi: 11n(4)/11ac(5)/11ax(6)/11be(7) | SSID vs BSSID | WPA3(SAE) | CAPWAP: UDP 5246/5247",
                keywords = "wifi,802.11ax,802.11ac,ssid,bssid,wpa2,wpa3,sae,capwap,5246,5247,ofdma,mimo,evil twin",
                tags = "Wi-Fi,CAPWAP,Wireless Security"
            ),
            GranularConcept(
                titleOrPrompt = "Cloud VPC-তে Internet Gateway vs NAT Gateway, Security Group vs NACL, এবং VXLAN (UDP 4789) বনাম VLAN কী?",
                answerBn = "Internet Gateway Public Subnet-এ ইনবাউন্ড ও আউটবাউন্ড ইন্টারনেট দেয়; NAT Gateway Private Subnet-কে শুধু Outbound ইন্টারনেট দেয়। Security Group হলো Stateful (Instance-লেভেল), আর NACL হলো Stateless (Subnet-লেভেল)। VXLAN (UDP 4789) ২৪-বিট VNI ব্যবহার করে ১৬ মিলিয়ন ওভারলে নেটওয়ার্ক দেয় (VLAN দেয় মাত্র ৪,০৯৬টি)।",
                shortOption = "NAT GW Private-কে শুধু Outbound দেয়; SG Stateful vs NACL Stateless; VXLAN (UDP 4789) = 16M নেটওয়ার্ক",
                explanationBn = "ক্লাউড মডেলে IaaS (EC2/VM), PaaS (App Engine/Heroku) এবং SaaS (Gmail/Microsoft 365) ৩টি স্তর রয়েছে।",
                formulaOrCli = "IGW vs NAT GW | SG(Stateful) vs NACL(Stateless) | VXLAN(UDP 4789): 16M VNIs | IaaS/PaaS/SaaS",
                keywords = "vpc,igw,nat gateway,security group,nacl,vxlan,4789,iaas,paas,saas,sd-wan,overlay",
                tags = "Cloud VPC,VXLAN,SDN"
            )
        )
        return buildFromCatalog(id, NetTopic.CLOUD_SDN.key, difficultyKey, questionTypeKey, catalog, rng)
    }

    fun generateCliToolsConcept(
        id: String,
        difficultyKey: String,
        questionTypeKey: String,
        rng: Random
    ): QuestionEntity {
        val catalog = listOf(
            GranularConcept(
                titleOrPrompt = "Windows `ipconfig /flushdns`, `/release`, `/renew`, `pathping`, `netstat -ano` এবং Linux `ip a`, `nc -zv`, `curl -Iv` কী কাজ করে?",
                answerBn = "Windows: `/flushdns` ত্রুটিপূর্ণ DNS ক্যাশ মোছে, `/release` ও `/renew` নতুন DHCP IP আনে, `pathping` প্রতি হপের প্যাকেট লস দেখায়, `netstat -ano` পোর্ট ও PID দেখায়। Linux: `ip a` / `ip r` (`ifconfig`-এর আধুনিক বিকল্প), `ss -tulnp` (পোর্ট লিসেনার), `nc -zv <ip> <port>` (পোর্ট খোলা টেস্ট), `curl -Iv <url>` (HTTP হেডার/TLS যাচাই)।",
                shortOption = "/flushdns ক্যাশ মোছে, /renew DHCP IP আনে, `nc -zv` পোর্ট টেস্ট ও `ss -tulnp` পোর্ট দেখায়",
                explanationBn = "`dig @8.8.8.8 domain +trace` দিলে Root থেকে Authoritative পর্যন্ত প্রতিটি DNS ধাপ দেখা যায়।",
                formulaOrCli = "Win: ipconfig /all|/flushdns|/renew | pathping || Linux: ip a | ip r | ss -tulnp | nc -zv | curl -Iv",
                keywords = "ipconfig,flushdns,release,renew,pathping,netstat,ip a,ss,nc,curl,dig,tcpdump,cli",
                tags = "Windows CLI,Linux CLI,Troubleshooting"
            ),
            GranularConcept(
                titleOrPrompt = "Cisco IOS মোড (`>`, `#`, `(config)#`), `copy running-config startup-config` (`wr`), ও `show interfaces`-এ CRC এরর কী বোঝায়?",
                answerBn = "Cisco CLI মোড: `>` User EXEC, `#` Privileged EXEC (`enable`), `(config)#` Global Config (`conf t`)। চলমান কনফিগ (`running-config`, RAM) স্থায়ী করতে (`startup-config`, NVRAM) অবশ্যই `copy running-config startup-config` (`wr`) দিতে হয়। আর `show interfaces`-এ CRC Error বা Late Collision দেখলে বুঝতে হবে কেবল নষ্ট বা Duplex Mismatch হয়েছে।",
                shortOption = "সেলফ-সেভ: `copy running-config startup-config` (wr); CRC/Late Collision মানে কেবল খারাপ বা Duplex Mismatch",
                explanationBn = "`show mac address-table`, `show vlan brief`, `show ip interface brief` ও `show ip route` Cisco ভাইভার সবচেয়ে জরুরি ৪ কমান্ড।",
                formulaOrCli = "enable -> conf t -> copy running-config startup-config (wr) | show interfaces (CRC/Duplex)",
                keywords = "cisco,ios,enable,conf t,running-config,startup-config,wr,crc,late collision,show mac,show vlan",
                tags = "Cisco IOS,CLI Commands"
            ),
            GranularConcept(
                titleOrPrompt = "Latency, Jitter, Packet Loss, Throughput vs Bandwidth, `iperf3` এবং Wireshark ফিল্টার কী কী?",
                answerBn = "Bandwidth=সর্বোচ্চ ক্ষমতা, Throughput=বাস্তবে সফল ডেটা হার, Latency=সময় (RTT), Jitter=Latency-র ওঠানামা (VoIP কলের শত্রু!)। লিংক স্পিড মাপতে `iperf3 -s`/`-c` চলে। Wireshark ডিসপ্লে ফিল্টার: `ip.addr == x.x.x.x`, `tcp.port == 443`, `tcp.flags.syn == 1`, `dns || icmp`।",
                shortOption = "Throughput হলো বাস্তব গতি, Jitter হলো Latency ওঠানামা; স্পিড মাপায় `iperf3`, Wireshark: `ip.addr==`, `tcp.port==`",
                explanationBn = "`tcpdump -i any -nn port 53` দিয়ে সার্ভারেই কমান্ড লাইনে প্যাকেট ক্যাপচার করা যায়।",
                formulaOrCli = "Throughput vs Bandwidth | Jitter(RTT variance) | iperf3 -c <host> | Wireshark: ip.addr==, tcp.port==",
                keywords = "latency,jitter,packet loss,throughput,bandwidth,iperf3,wireshark,tcpdump,filter,rtt",
                tags = "Performance,Wireshark,iPerf3"
            )
        )
        return buildFromCatalog(id, NetTopic.CLI_TOOLS.key, difficultyKey, questionTypeKey, catalog, rng)
    }
}
