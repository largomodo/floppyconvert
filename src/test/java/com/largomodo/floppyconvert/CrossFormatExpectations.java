package com.largomodo.floppyconvert;

import com.largomodo.floppyconvert.Ucon64Oracle.Converted;
import com.largomodo.floppyconvert.Ucon64Oracle.PartDigest;
import com.largomodo.floppyconvert.Ucon64Oracle.Rejected;
import com.largomodo.floppyconvert.Ucon64Oracle.Result;
import com.largomodo.floppyconvert.format.CopierFormat;

import java.util.List;
import java.util.Map;

/**
 * Pins FIG, SWC and UFO split output (part name + SHA1) for every Gd3ParityExpectations fixture, so edits to
 * shared code (SnesRom, SnesRomReader, NativeRomSplitter, SplitStrategyFactory, SyntheticRomFactory) cannot
 * change those formats unnoticed.
 * <p>
 * Keys are {@code <row id>|<FORMAT>}. A format that rejects a fixture is recorded in REJECTIONS with its message.
 * Entries are pasted from {@code CrossFormatStabilityTest#regenerate}, so they are our own output;
 * {@code CrossFormatStabilityTest#committedTableAgreesWithLiveUcon64} checks them against the ucon64 binary.
 */
public final class CrossFormatExpectations {

    // GENERATED-BEGIN: pasted from CrossFormatStabilityTest#regenerate
    private static final Map<String, List<PartDigest>> DIGESTS = Map.ofEntries(
            Map.entry("hirom-2|FIG", List.of(
                    new PartDigest("synthetic_hirom_2mbit_0kb.1", "1307a9bbcdffc02bf377e6c6d6ae843e7cdff17e")
            )),
            Map.entry("hirom-2|SWC", List.of(
                    new PartDigest("synthetic_hirom_2mbit_0kb.1", "9cb598389356dc7696475a45c6905fc662941c1e")
            )),
            Map.entry("hirom-2|UFO", List.of(
                    new PartDigest("synthetic_hirom_2mbit_0kb.1gm", "cb1b1acee3fc2e3ebc043bea292cb4e6d4e1e562"),
                    new PartDigest("synthetic_hirom_2mbit_0kb.2gm", "4335f7e8c5e0bfa9657488405483fb0dd9bb83d7")
            )),
            Map.entry("hirom-4|FIG", List.of(
                    new PartDigest("synthetic_hirom_4mbit_0kb.1", "cbb19b35923c23bc863ec8b1609dba77776e9df0")
            )),
            Map.entry("hirom-4|SWC", List.of(
                    new PartDigest("synthetic_hirom_4mbit_0kb.1", "f1e6b66a704cd343e1f51ac75d6ff39d1a44a35f")
            )),
            Map.entry("hirom-4|UFO", List.of(
                    new PartDigest("synthetic_hirom_4mbit_0kb.1gm", "4aff5f295b3a8a4ef8eb1cc990f84301949d73a8"),
                    new PartDigest("synthetic_hirom_4mbit_0kb.2gm", "ed23d523eaa89632edf3186d6f81e2d1884ab469")
            )),
            Map.entry("hirom-8|FIG", List.of(
                    new PartDigest("synthetic_hirom_8mbit_0kb.1", "ce8abcc99702e44d995bc2cd53cb78640e20982d"),
                    new PartDigest("synthetic_hirom_8mbit_0kb.2", "451057e56e1a4bf1eca5888c85a8e80475f573a3")
            )),
            Map.entry("hirom-8|SWC", List.of(
                    new PartDigest("synthetic_hirom_8mbit_0kb.1", "06e5ea780b6cb532234a05f8eef89ad41ca7c2ff"),
                    new PartDigest("synthetic_hirom_8mbit_0kb.2", "c3016e416cf129f037c1af5b606aa52fcacfb3cc")
            )),
            Map.entry("hirom-8|UFO", List.of(
                    new PartDigest("synthetic_hirom_8mbit_0kb.1gm", "2003dbfdbb3136cc3b597dd26514ad01da3f4e44"),
                    new PartDigest("synthetic_hirom_8mbit_0kb.2gm", "f58a2aaeefdeda98c56a7eeb27272bc30ec4285d")
            )),
            Map.entry("hirom-10|FIG", List.of(
                    new PartDigest("synthetic_hirom_10mbit_0kb.1", "a138262dbe872c8c53159b679e7d119dfbcb664a"),
                    new PartDigest("synthetic_hirom_10mbit_0kb.2", "28208a6228aef6f1eb91fb8714b94a03d4ed4b5c"),
                    new PartDigest("synthetic_hirom_10mbit_0kb.3", "5801e66fe6028559a1bc644a8394f2fec4d92270")
            )),
            Map.entry("hirom-10|SWC", List.of(
                    new PartDigest("synthetic_hirom_10mbit_0kb.1", "3bae6f6e086b4d53046b2605b68734f30f9ba55b"),
                    new PartDigest("synthetic_hirom_10mbit_0kb.2", "9412b6f229ff17e0c5d3c4f1db329ff2d8fcc104"),
                    new PartDigest("synthetic_hirom_10mbit_0kb.3", "4ae06389b04d869bbf956d96b092995accda3c27")
            )),
            Map.entry("hirom-10|UFO", List.of(
                    new PartDigest("synthetic_hirom_10mbit_0kb.1gm", "809ec2a0b193733573c0bc1d28a6cf3ca2aa4715"),
                    new PartDigest("synthetic_hirom_10mbit_0kb.2gm", "46ab508d1cb880f26a2eab69e892c57604f06497"),
                    new PartDigest("synthetic_hirom_10mbit_0kb.3gm", "f9c020589088543599062a37c84880a5bda7a1df"),
                    new PartDigest("synthetic_hirom_10mbit_0kb.4gm", "383b52d967617019a5840391f76c11fdfbfa4151")
            )),
            Map.entry("hirom-12|FIG", List.of(
                    new PartDigest("synthetic_hirom_12mbit_0kb.1", "758b739d73cdff7f22d5c17380645ecaff345ec4"),
                    new PartDigest("synthetic_hirom_12mbit_0kb.2", "204ad7550c126c7430d2918e08fef477afb134da"),
                    new PartDigest("synthetic_hirom_12mbit_0kb.3", "acd8514d67ab37fed0a8a406c76d7d45b75ff64a")
            )),
            Map.entry("hirom-12|SWC", List.of(
                    new PartDigest("synthetic_hirom_12mbit_0kb.1", "92d2e2a0f76d178ec7928f4b910647398fbefe42"),
                    new PartDigest("synthetic_hirom_12mbit_0kb.2", "4a9e2de808218a0dcc6974d3eb1177e10e105aae"),
                    new PartDigest("synthetic_hirom_12mbit_0kb.3", "218fb4870214e59389374794344ba66561463e8b")
            )),
            Map.entry("hirom-12|UFO", List.of(
                    new PartDigest("synthetic_hirom_12mbit_0kb.1gm", "4df3852283c451c95ccf4ad2d1d8adbed6160fe7"),
                    new PartDigest("synthetic_hirom_12mbit_0kb.2gm", "5075f028c6ceb0037a2da3f0ce28275c590f421e"),
                    new PartDigest("synthetic_hirom_12mbit_0kb.3gm", "b42f6215d36993a991ac9c75c25ba2cd0ea15c31"),
                    new PartDigest("synthetic_hirom_12mbit_0kb.4gm", "65447f8cd046ee2e849619a552c44e0cdd6d6c5d")
            )),
            Map.entry("hirom-16|FIG", List.of(
                    new PartDigest("synthetic_hirom_16mbit_0kb.1", "4f78ca36925b75155089308c73d3d2d038150a60"),
                    new PartDigest("synthetic_hirom_16mbit_0kb.2", "6efcc05c041e36539d20f20e7d98ccb66596de43"),
                    new PartDigest("synthetic_hirom_16mbit_0kb.3", "6d2a61463125b309c974066f9fcc2ee472d7666f"),
                    new PartDigest("synthetic_hirom_16mbit_0kb.4", "97220a70963b40b898e694c3330ff593a9c601c5")
            )),
            Map.entry("hirom-16|SWC", List.of(
                    new PartDigest("synthetic_hirom_16mbit_0kb.1", "2a84d4acbb9276e3298a13057ee93fd869ad19c8"),
                    new PartDigest("synthetic_hirom_16mbit_0kb.2", "e0755667bad7a09cdf58c9aa90e77e1974a0e0fc"),
                    new PartDigest("synthetic_hirom_16mbit_0kb.3", "49f3c06ea627f72dbf94a091959ce64b20ce1fa9"),
                    new PartDigest("synthetic_hirom_16mbit_0kb.4", "1797e038e85ba93e2258c1cc16bf00341584e89e")
            )),
            Map.entry("hirom-16|UFO", List.of(
                    new PartDigest("synthetic_hirom_16mbit_0kb.1gm", "5ac486d3f1c4beb02a5347fdd3474715718c1bd5"),
                    new PartDigest("synthetic_hirom_16mbit_0kb.2gm", "c38273f86118893680648b4f3e4cbabb479d1f64"),
                    new PartDigest("synthetic_hirom_16mbit_0kb.3gm", "c342b9b841537222486652546f5b40c37db6160d"),
                    new PartDigest("synthetic_hirom_16mbit_0kb.4gm", "6aeaa0e97b0e291a116130cc1573d91d61e7d860")
            )),
            Map.entry("hirom-16-sram8|FIG", List.of(
                    new PartDigest("synthetic_hirom_16mbit_8kb.1", "84f98bec7669a0a999de1cbd2a98af929b9e164e"),
                    new PartDigest("synthetic_hirom_16mbit_8kb.2", "3627ea41919de71380781674ea012ad52ec81327"),
                    new PartDigest("synthetic_hirom_16mbit_8kb.3", "cda7985d3c30c12879758c8914ed2f393792a216"),
                    new PartDigest("synthetic_hirom_16mbit_8kb.4", "35dc9899bad65c23dd5247f2b4d609961d1c7512")
            )),
            Map.entry("hirom-16-sram8|SWC", List.of(
                    new PartDigest("synthetic_hirom_16mbit_8kb.1", "9d38794215d52c0b69a2a72c56e10221aa2b3fae"),
                    new PartDigest("synthetic_hirom_16mbit_8kb.2", "149cda3664506463d748dcfa8bbea6c6bd4a7080"),
                    new PartDigest("synthetic_hirom_16mbit_8kb.3", "5ecef85edb06a27c57b587aedf01614435d0e7b1"),
                    new PartDigest("synthetic_hirom_16mbit_8kb.4", "64df7068d53e13d908e40cb658cae65d289cd533")
            )),
            Map.entry("hirom-16-sram8|UFO", List.of(
                    new PartDigest("synthetic_hirom_16mbit_8kb.1gm", "3487c0d45b28e75f5c69815490570dc1d10997c3"),
                    new PartDigest("synthetic_hirom_16mbit_8kb.2gm", "1b811be06a39569e423408b0f6f86a800496b70c"),
                    new PartDigest("synthetic_hirom_16mbit_8kb.3gm", "2dfabd234ab7b382d8610b8489c046116f7a767b"),
                    new PartDigest("synthetic_hirom_16mbit_8kb.4gm", "b85230e78f3e716087bf36d2ac392b105b1978f9")
            )),
            Map.entry("hirom-20|FIG", List.of(
                    new PartDigest("synthetic_hirom_20mbit_0kb.1", "6835d04d46fc57c54ba912d13bd4929e18ea685b"),
                    new PartDigest("synthetic_hirom_20mbit_0kb.2", "ef10b07100ffe4f5a923ab43187ac5333795108e"),
                    new PartDigest("synthetic_hirom_20mbit_0kb.3", "58ff0883d1597f2d9f01a4bcecc9661dcab0f86c"),
                    new PartDigest("synthetic_hirom_20mbit_0kb.4", "2ce076e6e481fa4cf24744924d449e9ca07df344"),
                    new PartDigest("synthetic_hirom_20mbit_0kb.5", "e97b626e53d3c7584a49c95ada0f63f0a2c533c6")
            )),
            Map.entry("hirom-20|SWC", List.of(
                    new PartDigest("synthetic_hirom_20mbit_0kb.1", "dfeb877fee44e3ac891b931e85ba0ea20810e5ab"),
                    new PartDigest("synthetic_hirom_20mbit_0kb.2", "7bd377fa7aeac1e6fd217aadec609725f358d8a3"),
                    new PartDigest("synthetic_hirom_20mbit_0kb.3", "31a715084347f107f6e26a4c240228aaafcfd17d"),
                    new PartDigest("synthetic_hirom_20mbit_0kb.4", "c14032e7ab6880a89032d6372b8c6104c690addb"),
                    new PartDigest("synthetic_hirom_20mbit_0kb.5", "a4c91a7f6a076f52db5e19e59147fea08f24cdd0")
            )),
            Map.entry("hirom-20|UFO", List.of(
                    new PartDigest("synthetic_hirom_20mbit_0kb.1gm", "d18f323c40a424ec6c896ef63b589badcd5d0509"),
                    new PartDigest("synthetic_hirom_20mbit_0kb.2gm", "3a1c5c151a1db8f2fa15fec629ae15e70e6f9fd4"),
                    new PartDigest("synthetic_hirom_20mbit_0kb.3gm", "398f5285197d05cc902b3e30bbe85ed2358cb465"),
                    new PartDigest("synthetic_hirom_20mbit_0kb.4gm", "9077f400cf97c8042e8eb029f16fa5bdbb1b27ce"),
                    new PartDigest("synthetic_hirom_20mbit_0kb.5gm", "7bb590ea6dbff1cf7ba97bd04cefecb2eb2ed443"),
                    new PartDigest("synthetic_hirom_20mbit_0kb.6gm", "3712410c5db89e989af912649cc8fba884893be6")
            )),
            Map.entry("hirom-24|FIG", List.of(
                    new PartDigest("synthetic_hirom_24mbit_0kb.1", "7fe03ccfcab96d5650dc9b7b58463004b23e6926"),
                    new PartDigest("synthetic_hirom_24mbit_0kb.2", "2d4ceab5272d891cd0772dc745d991d494230781"),
                    new PartDigest("synthetic_hirom_24mbit_0kb.3", "2c059351d4743bb6b9ad81469c405f0e1018c1d6"),
                    new PartDigest("synthetic_hirom_24mbit_0kb.4", "522bbef5ac56e35c0445dbc292585eee2d47d0f9"),
                    new PartDigest("synthetic_hirom_24mbit_0kb.5", "5020f4e8261ff7bd92ffe09035fc9a978fec224a"),
                    new PartDigest("synthetic_hirom_24mbit_0kb.6", "5c3bc771df3ce00694e165df4a16e52a09318f63")
            )),
            Map.entry("hirom-24|SWC", List.of(
                    new PartDigest("synthetic_hirom_24mbit_0kb.1", "d159a173b09a89f3ca185969a36f2d12c90483a1"),
                    new PartDigest("synthetic_hirom_24mbit_0kb.2", "d4876798ee119af8630cf02eb0ec6c82220ead99"),
                    new PartDigest("synthetic_hirom_24mbit_0kb.3", "a1708caae55cdc1e61d99cbc231cb411ce53fe00"),
                    new PartDigest("synthetic_hirom_24mbit_0kb.4", "b46bafa8206a3b0bd8390fd1a03bc39032280fb8"),
                    new PartDigest("synthetic_hirom_24mbit_0kb.5", "14a1eb0328ec0209f657ecf4ed2644e570676799"),
                    new PartDigest("synthetic_hirom_24mbit_0kb.6", "7182f5f65dc4140eef9d88f27749c08f970d618e")
            )),
            Map.entry("hirom-24|UFO", List.of(
                    new PartDigest("synthetic_hirom_24mbit_0kb.1gm", "187dea72c6d50b5bfb0bfeca3af5c25de4fdbcab"),
                    new PartDigest("synthetic_hirom_24mbit_0kb.2gm", "976ba4ce76ba2fd617f9426572986684220dc241"),
                    new PartDigest("synthetic_hirom_24mbit_0kb.3gm", "eefbe20405f19c96135615d7f73f9bdb3b33cab6"),
                    new PartDigest("synthetic_hirom_24mbit_0kb.4gm", "b878d0732c9aa5495e33e41af6ee19f457fc7d95"),
                    new PartDigest("synthetic_hirom_24mbit_0kb.5gm", "c327aa5f599b25b83de5397218b7117e58437dc2"),
                    new PartDigest("synthetic_hirom_24mbit_0kb.6gm", "0c2d4aa851546870521b9fdd6fe584f1084bbda3")
            )),
            Map.entry("hirom-28|FIG", List.of(
                    new PartDigest("synthetic_hirom_28mbit_0kb.1", "7001a9be615ef3742f0b22a3aad608b0d87c9c07"),
                    new PartDigest("synthetic_hirom_28mbit_0kb.2", "de99efd009584ba3b35535c0e4185e09ff04618f"),
                    new PartDigest("synthetic_hirom_28mbit_0kb.3", "101fa9ffbf88f6d84125bc791177715f763b68c3"),
                    new PartDigest("synthetic_hirom_28mbit_0kb.4", "e6ac26a76f704be71aac859457a658f160387583"),
                    new PartDigest("synthetic_hirom_28mbit_0kb.5", "2c70f45630399e956a4f744bbe948361a4314667"),
                    new PartDigest("synthetic_hirom_28mbit_0kb.6", "388e2ced40ec81666ab725767768b877a091b0b0"),
                    new PartDigest("synthetic_hirom_28mbit_0kb.7", "c4389c0931a0fd75d2b7db757c9693665a7e04d7")
            )),
            Map.entry("hirom-28|SWC", List.of(
                    new PartDigest("synthetic_hirom_28mbit_0kb.1", "d6ed6f18e3b8e25cbebaa87047b89a1a53fe498e"),
                    new PartDigest("synthetic_hirom_28mbit_0kb.2", "7f16c29a2b2072935db868b0ecfc3c7ce79a4d43"),
                    new PartDigest("synthetic_hirom_28mbit_0kb.3", "30f2f6927d198e655712399132d15c52214b8e76"),
                    new PartDigest("synthetic_hirom_28mbit_0kb.4", "1c79044e5abdbdc4fb250ba2f43c3b01bb434634"),
                    new PartDigest("synthetic_hirom_28mbit_0kb.5", "7e877e86074059ca10bcd8e8dac8f037bd0b0c60"),
                    new PartDigest("synthetic_hirom_28mbit_0kb.6", "4cd290912cbb1e7d96add83cda68d1a18d07a83f"),
                    new PartDigest("synthetic_hirom_28mbit_0kb.7", "e3a7eafa5e234afb10a97ee954d12bf1a5bc797b")
            )),
            Map.entry("hirom-28|UFO", List.of(
                    new PartDigest("synthetic_hirom_28mbit_0kb.1gm", "7237f7c1358d13545877f543a3e4fb6e48008df2"),
                    new PartDigest("synthetic_hirom_28mbit_0kb.2gm", "c38e08a9748e1e79a1c0c47f77b29db6fc5b378e"),
                    new PartDigest("synthetic_hirom_28mbit_0kb.3gm", "b66cc124dc7b3ebf4571fa3a649f42922846e542"),
                    new PartDigest("synthetic_hirom_28mbit_0kb.4gm", "aa5ecde6a7d3284f5ed9cb5a3add8a9a0f66c4ec"),
                    new PartDigest("synthetic_hirom_28mbit_0kb.5gm", "eaa769c47b3e5fc4510dd4fc9cbcf3367591b388"),
                    new PartDigest("synthetic_hirom_28mbit_0kb.6gm", "24786af7dafa210a27e0a453f2b9e0757566db77"),
                    new PartDigest("synthetic_hirom_28mbit_0kb.7gm", "7b70eef5a4f6c036bd43ce17758c8b6b1527a6f7")
            )),
            Map.entry("hirom-32|FIG", List.of(
                    new PartDigest("synthetic_hirom_32mbit_0kb.1", "9d8541174d679e63206c7470f7ec966ff817964a"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.2", "5a37a510e327c60c366fbf0c3b13c04ba541f304"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.3", "0370145b464d23fccfe9000597266426a703acb9"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.4", "94fce4bddc4f878778a0ce278a6e56c84cc744e2"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.5", "1b617fb867dfb79472fecd54a7b24da82121b6c3"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.6", "ca63c64e48aacef109a02c942860db813b706c9a"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.7", "4d62bece7b519518c1a5c03349913b7a43d751c9"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.8", "5acf6cec588e3b73670c43b7755ce395b6a4d233")
            )),
            Map.entry("hirom-32|SWC", List.of(
                    new PartDigest("synthetic_hirom_32mbit_0kb.1", "36cd84ae257d7abe904c04bee4871291f6378f5a"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.2", "5de56fa127cee5bdb076ea754fe2e38ec8bfee29"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.3", "2a8f96042609f47808595310a0104b237abb3901"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.4", "3d0455831dbec6680a4c35616bdf75f35bbeb327"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.5", "0cd18cf0a7024bb81deca0a5071cbf0498c0dc4a"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.6", "6f0a961fe64f3aef6bdee60937e69a533edf3f7a"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.7", "72b143c542e34498626dc67689dc373f3e7e52de"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.8", "21820aa3f3fa71a8b01c7371a3fd7dcfb4cfcbcb")
            )),
            Map.entry("hirom-32|UFO", List.of(
                    new PartDigest("synthetic_hirom_32mbit_0kb.1gm", "67e7d06b6fce309d7b4e8151aa6a6a8ee23653ce"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.2gm", "dc7ddadeb14cfbf60376d5565348235e0262efbf"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.3gm", "df9e5c3f7dcbaaef613c0c6d9b18a53c602b136a"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.4gm", "1b8a0f3611ffce4680a21e1fa0387217354d5e59"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.5gm", "395e4481eaf52bc8fef8b028df0798081a4115d8"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.6gm", "de39e6a4495c8b0a569af1cba5793cc05490a059"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.7gm", "32df975f457e0db326e086fe69306e101cf469cd"),
                    new PartDigest("synthetic_hirom_32mbit_0kb.8gm", "fbe2a05f1f7573a00866300e51d99a389881a9d4")
            )),
            Map.entry("hirom-32-sram8|FIG", List.of(
                    new PartDigest("synthetic_hirom_32mbit_8kb.1", "9bcfb06470fb31d4eac688b21601bb467d997400"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.2", "aa3b77c965f6cfda7029a7ab949f897b1e568af0"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.3", "890ac2895259b07f667c9bc3705f6663da46d398"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.4", "14e15890248686609ffe604cba0f41803ddf0d67"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.5", "d49447248aa76d8b5176ab43281ac3b607a578ff"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.6", "80587c0ce91a4fda71f8c9a6446ecfd83229ad35"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.7", "9ec30581cf7e4f25d7af1733959834727dcdad44"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.8", "acd1b1cbe36c6f37c62f119fb2ff68970565fb1e")
            )),
            Map.entry("hirom-32-sram8|SWC", List.of(
                    new PartDigest("synthetic_hirom_32mbit_8kb.1", "dddc591520dbb63afd6cb0f2070d24510d3dabad"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.2", "cc64cf13b38d0a41e8ebab699b123f10faa7d257"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.3", "5474184da41807bf3bed92abd7c47a2074b43299"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.4", "669331d446a4ace17da0f586a133e63afcf6b53c"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.5", "ebd48092adbfe6fa54bd5d37980a37cd4c2fc8fc"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.6", "c87c75721037e631595b861e9d111e1cb7096270"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.7", "134d8522824e89f45cbbf30c031c025195a245bd"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.8", "ea8590f9bccab30ea737d87482d21faa3140143f")
            )),
            Map.entry("hirom-32-sram8|UFO", List.of(
                    new PartDigest("synthetic_hirom_32mbit_8kb.1gm", "3396850f4c3c7489d2c04b02926a9bf910260000"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.2gm", "ddc118173364d43e71a61b8dee996530f4214dff"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.3gm", "17aec689ea83ec1b2e226e24bcfc3559ae978bd3"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.4gm", "0fb89815c8d2afd48523745e3bd854f262aeac26"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.5gm", "d7193739d1f8f154b34dfced175d37b9c92400a1"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.6gm", "cbb98bbbdc4d1c5ebf2e68390af876ffa4c6ccf3"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.7gm", "fc07011a081845269d36ac32d6fc5fab4dbc8247"),
                    new PartDigest("synthetic_hirom_32mbit_8kb.8gm", "346a7a2dcf76c73e78af8d81bfc7e063d1808f6e")
            )),
            Map.entry("lorom-4|FIG", List.of(
                    new PartDigest("synthetic_lorom_4mbit_0kb.1", "85f9fc04fd875b6c25bcada3f16f78520b08eb99")
            )),
            Map.entry("lorom-4|SWC", List.of(
                    new PartDigest("synthetic_lorom_4mbit_0kb.1", "4ecd8225aef67970a895e554db0659dd0b12eb86")
            )),
            Map.entry("lorom-4|UFO", List.of(
                    new PartDigest("synthetic_lorom_4mbit_0kb.1gm", "5b7a8da7126ca3d50cc86567092f22e2a758511d")
            )),
            Map.entry("lorom-8|FIG", List.of(
                    new PartDigest("synthetic_lorom_8mbit_0kb.1", "553de633fb4dd2bb965f6873f6591f7ef4129d5b"),
                    new PartDigest("synthetic_lorom_8mbit_0kb.2", "3442b96988b37079e2333e651e67fe6d12d1bf53")
            )),
            Map.entry("lorom-8|SWC", List.of(
                    new PartDigest("synthetic_lorom_8mbit_0kb.1", "a77c0de2af6e32979a6fde467132dd6bf334624c"),
                    new PartDigest("synthetic_lorom_8mbit_0kb.2", "2ded538d167382a9b2b8a5781935f43b36a7e744")
            )),
            Map.entry("lorom-8|UFO", List.of(
                    new PartDigest("synthetic_lorom_8mbit_0kb.1gm", "9c91186902c556105f128ac5d09efacc95d42bf0"),
                    new PartDigest("synthetic_lorom_8mbit_0kb.2gm", "e3b43d07a5f9a088e7ba08b303e080e95d8fe018")
            )),
            Map.entry("lorom-10|FIG", List.of(
                    new PartDigest("synthetic_lorom_10mbit_0kb.1", "b3f3c11e2e1d66948b7e85ab23f2d3a1e9af3d11"),
                    new PartDigest("synthetic_lorom_10mbit_0kb.2", "4b86f6dbaccc2ae0bc829c6dd6f4a9608d08befa"),
                    new PartDigest("synthetic_lorom_10mbit_0kb.3", "89b9f375137c681077c80186292565e16cea1e2d")
            )),
            Map.entry("lorom-10|SWC", List.of(
                    new PartDigest("synthetic_lorom_10mbit_0kb.1", "ce508b9689162e74c523502712baff2c3db37d15"),
                    new PartDigest("synthetic_lorom_10mbit_0kb.2", "646a112128114b17c549c5683ab99612beaa9f59"),
                    new PartDigest("synthetic_lorom_10mbit_0kb.3", "6b527d8d0c193a29eafbfab729b3992f82d52deb")
            )),
            Map.entry("lorom-10|UFO", List.of(
                    new PartDigest("synthetic_lorom_10mbit_0kb.1gm", "b5cc274b2e3ca52311e92ff86252ca377d8560f4"),
                    new PartDigest("synthetic_lorom_10mbit_0kb.2gm", "064405ba9edbb225fe2387b7830002557632f808"),
                    new PartDigest("synthetic_lorom_10mbit_0kb.3gm", "8225283c950ebe0ff9323b26ec895fbabdc05370")
            )),
            Map.entry("lorom-12-sram2-dsp|FIG", List.of(
                    new PartDigest("synthetic_lorom_12mbit_2kb_dsp.1", "c1d619fe4c6c064821f72bfdf71dee97f8d0801d"),
                    new PartDigest("synthetic_lorom_12mbit_2kb_dsp.2", "3a4af6b91aa67f664c4cf1acd0692292e9c23e64"),
                    new PartDigest("synthetic_lorom_12mbit_2kb_dsp.3", "ee8ffe5bcf905bdff6c19d0c8af5cc753320a975")
            )),
            Map.entry("lorom-12-sram2-dsp|SWC", List.of(
                    new PartDigest("synthetic_lorom_12mbit_2kb_dsp.1", "1c237098fbada05eccb2b22a6c2156d0172883d0"),
                    new PartDigest("synthetic_lorom_12mbit_2kb_dsp.2", "688a32e1a2d3fb0ba4e1f38fa3b857a411d74329"),
                    new PartDigest("synthetic_lorom_12mbit_2kb_dsp.3", "aa589abaf3d4ba545f809b007f19116113e0fbad")
            )),
            Map.entry("lorom-12-sram2-dsp|UFO", List.of(
                    new PartDigest("synthetic_lorom_12mbit_2kb_dsp.1gm", "8780282e321149db1c5c764d0061917609874135"),
                    new PartDigest("synthetic_lorom_12mbit_2kb_dsp.2gm", "ce396c1f22647f90145a98c32da0c1a7dd5e6dc9"),
                    new PartDigest("synthetic_lorom_12mbit_2kb_dsp.3gm", "c66645cf4274ddbf23361383894bb56d98e78c2e")
            )),
            Map.entry("lorom-16|FIG", List.of(
                    new PartDigest("synthetic_lorom_16mbit_0kb.1", "e7da7e9b46ea2e98274d8dc41182296861e42598"),
                    new PartDigest("synthetic_lorom_16mbit_0kb.2", "6976881a79aff3c13147ab1454a0a1552ed7188b"),
                    new PartDigest("synthetic_lorom_16mbit_0kb.3", "e0ab6da1dc30e79dcbc25e46a4b78ae2d4d1906d"),
                    new PartDigest("synthetic_lorom_16mbit_0kb.4", "ea0193e9b54598b38c035653fd71ee591458e974")
            )),
            Map.entry("lorom-16|SWC", List.of(
                    new PartDigest("synthetic_lorom_16mbit_0kb.1", "5b4fd9b9ec4c012e28262cd7c51c43cd0e998a92"),
                    new PartDigest("synthetic_lorom_16mbit_0kb.2", "a2c7f85de39a07e58669eecf467257bcc06a7334"),
                    new PartDigest("synthetic_lorom_16mbit_0kb.3", "f43a3c00fcab89622d4360398928b89c99ed87d7"),
                    new PartDigest("synthetic_lorom_16mbit_0kb.4", "e190d7da37f26c81544ca0eaebadef98421b1bdf")
            )),
            Map.entry("lorom-16|UFO", List.of(
                    new PartDigest("synthetic_lorom_16mbit_0kb.1gm", "8074d0406f7c1c9b19d5c877833ea46319e666b0"),
                    new PartDigest("synthetic_lorom_16mbit_0kb.2gm", "b08f629d846c472aaf835f68d0637edca3d9286a"),
                    new PartDigest("synthetic_lorom_16mbit_0kb.3gm", "6a2bd03a8e64998530c80dae9cd35dc5887ae8d7"),
                    new PartDigest("synthetic_lorom_16mbit_0kb.4gm", "f8404bf8e67be5ef2a9e2f4c144843b6ecfeccfa")
            )),
            Map.entry("lorom-16-chipset-f6|FIG", List.of(
                    new PartDigest("synthetic_lorom_16mbit_0kb_chipf6.1", "fa4229459605c88871cdc7906fcdaab15ed9e413"),
                    new PartDigest("synthetic_lorom_16mbit_0kb_chipf6.2", "4fc9e6cb8d0817cc9849645ef2f640ffe33506e3"),
                    new PartDigest("synthetic_lorom_16mbit_0kb_chipf6.3", "4f31944422f2b789640aa9f7568d6e95384ef29f"),
                    new PartDigest("synthetic_lorom_16mbit_0kb_chipf6.4", "01e7c63ee257e980e706ef7c22f49370e4f50295")
            )),
            Map.entry("lorom-16-chipset-f6|SWC", List.of(
                    new PartDigest("synthetic_lorom_16mbit_0kb_chipf6.1", "2b056b4ac62093598ab4737f7d44815f4f6348ca"),
                    new PartDigest("synthetic_lorom_16mbit_0kb_chipf6.2", "a2c7f85de39a07e58669eecf467257bcc06a7334"),
                    new PartDigest("synthetic_lorom_16mbit_0kb_chipf6.3", "f43a3c00fcab89622d4360398928b89c99ed87d7"),
                    new PartDigest("synthetic_lorom_16mbit_0kb_chipf6.4", "e190d7da37f26c81544ca0eaebadef98421b1bdf")
            )),
            Map.entry("lorom-16-chipset-f6|UFO", List.of(
                    new PartDigest("synthetic_lorom_16mbit_0kb_chipf6.1gm", "907367dbaace46c7e3e710798dfd0133551ed34e"),
                    new PartDigest("synthetic_lorom_16mbit_0kb_chipf6.2gm", "064df218aa240169c9ad6710712b033b0a86d9a1"),
                    new PartDigest("synthetic_lorom_16mbit_0kb_chipf6.3gm", "c6d5371f40de32bd617a4ddd1c8926da2d8ae05e"),
                    new PartDigest("synthetic_lorom_16mbit_0kb_chipf6.4gm", "6f87cf3cf33723e67905e6150134b54e89f0c3f6")
            )),
            Map.entry("lorom-8-superfx|FIG", List.of(
                    new PartDigest("synthetic_lorom_8mbit_0kb_chip13.1", "764ce9c3e7598be5541c0de999885e4bbc978089"),
                    new PartDigest("synthetic_lorom_8mbit_0kb_chip13.2", "c025bc8e50970350576d5957e4549ee7f2ae2d97")
            )),
            Map.entry("lorom-8-superfx|SWC", List.of(
                    new PartDigest("synthetic_lorom_8mbit_0kb_chip13.1", "e46044f9e6f7dbb5ac5fc56755840322d3425c85"),
                    new PartDigest("synthetic_lorom_8mbit_0kb_chip13.2", "f29f4edd914f9bd927897f259a3c23912a389b4f")
            )),
            Map.entry("lorom-8-superfx|UFO", List.of(
                    new PartDigest("synthetic_lorom_8mbit_0kb_chip13.1gm", "3e791298d691023a46f865cc1291078fd4033369"),
                    new PartDigest("synthetic_lorom_8mbit_0kb_chip13.2gm", "80490567a69f6b4d7ad6ae570808158cb1d3c44a")
            )),
            Map.entry("lorom-8-satellaview|FIG", List.of(
                    new PartDigest("synthetic_satellaview_lorom_8mbit.1", "f3c92637aac542e9b86804ec3c507d403fed745e"),
                    new PartDigest("synthetic_satellaview_lorom_8mbit.2", "3442b96988b37079e2333e651e67fe6d12d1bf53")
            )),
            Map.entry("lorom-8-satellaview|SWC", List.of(
                    new PartDigest("synthetic_satellaview_lorom_8mbit.1", "faf51d94340db85669c19d5a026946bf170382a6"),
                    new PartDigest("synthetic_satellaview_lorom_8mbit.2", "2ded538d167382a9b2b8a5781935f43b36a7e744")
            )),
            Map.entry("lorom-8-satellaview|UFO", List.of(
                    new PartDigest("synthetic_satellaview_lorom_8mbit.1gm", "9a0d46fe0c77dcbe788d07c625501cb4ee104f47"),
                    new PartDigest("synthetic_satellaview_lorom_8mbit.2gm", "e3b43d07a5f9a088e7ba08b303e080e95d8fe018")
            )),
            Map.entry("hirom-8-satellaview|FIG", List.of(
                    new PartDigest("synthetic_satellaview_hirom_8mbit.1", "d2ab29e633d0f8cd7c3c5b6d43250fc8f73cf3b8"),
                    new PartDigest("synthetic_satellaview_hirom_8mbit.2", "451057e56e1a4bf1eca5888c85a8e80475f573a3")
            )),
            Map.entry("hirom-8-satellaview|SWC", List.of(
                    new PartDigest("synthetic_satellaview_hirom_8mbit.1", "5b7d2c3241edc94d52086e1dba01618e8e00d0a9"),
                    new PartDigest("synthetic_satellaview_hirom_8mbit.2", "c3016e416cf129f037c1af5b606aa52fcacfb3cc")
            )),
            Map.entry("hirom-8-satellaview|UFO", List.of(
                    new PartDigest("synthetic_satellaview_hirom_8mbit.1gm", "053805fa5034a014c4c2d698b50a7385bd278a56"),
                    new PartDigest("synthetic_satellaview_hirom_8mbit.2gm", "f58a2aaeefdeda98c56a7eeb27272bc30ec4285d")
            )),
            Map.entry("lorom-20|FIG", List.of(
                    new PartDigest("synthetic_lorom_20mbit_0kb.1", "a02291addf344889127ad70bab8d35ae7fef88c8"),
                    new PartDigest("synthetic_lorom_20mbit_0kb.2", "68ab19e9de8ab17cd8b5a446e27f1f2752f323d6"),
                    new PartDigest("synthetic_lorom_20mbit_0kb.3", "2ec564f142baefcf66e246b8fae7f6b09b86e86c"),
                    new PartDigest("synthetic_lorom_20mbit_0kb.4", "869aa722d83b56ad5b455c4c4c938c4f66eb6e08"),
                    new PartDigest("synthetic_lorom_20mbit_0kb.5", "a3e12f76d78dba5a122a3ca56621644c87561b1b")
            )),
            Map.entry("lorom-20|SWC", List.of(
                    new PartDigest("synthetic_lorom_20mbit_0kb.1", "5e913ed6b129501398c760d6b9d1c83633c41275"),
                    new PartDigest("synthetic_lorom_20mbit_0kb.2", "4a742ba7ead76be8e2ade1a2d3a65b31fe0c99de"),
                    new PartDigest("synthetic_lorom_20mbit_0kb.3", "71b84e709ccf5ee71aacd15ac20ee0fc873aee23"),
                    new PartDigest("synthetic_lorom_20mbit_0kb.4", "9f6d972ec2464d9d63707526f86ab80bb59397e3"),
                    new PartDigest("synthetic_lorom_20mbit_0kb.5", "03364717eed02f86f2687f3ebe68ed6fafb5b63e")
            )),
            Map.entry("lorom-20|UFO", List.of(
                    new PartDigest("synthetic_lorom_20mbit_0kb.1gm", "31c265b07134e1935ac6c93d1b172eb1466c847d"),
                    new PartDigest("synthetic_lorom_20mbit_0kb.2gm", "74dfebcfbbb732be2efa6486d4c7d3fcd298c9bc"),
                    new PartDigest("synthetic_lorom_20mbit_0kb.3gm", "6ffcc679743d4cad4945eb0dab88c5b91f140bdb"),
                    new PartDigest("synthetic_lorom_20mbit_0kb.4gm", "55331e74d434a386cf00b43b3fc57f7c08c40e13"),
                    new PartDigest("synthetic_lorom_20mbit_0kb.5gm", "f54d697674323f3e255d953475ab2c6c48224ea2")
            )),
            Map.entry("lorom-24|FIG", List.of(
                    new PartDigest("synthetic_lorom_24mbit_0kb.1", "fecf84662327d14f16a3dc35609640d36dfc0cbb"),
                    new PartDigest("synthetic_lorom_24mbit_0kb.2", "b88264375d93cc1f27d74648d653d2e6e63d476b"),
                    new PartDigest("synthetic_lorom_24mbit_0kb.3", "5ae0d9ab9d766bbc78edbe7f4f758a7a7cac8884"),
                    new PartDigest("synthetic_lorom_24mbit_0kb.4", "309a26e275014d5d9366495ced5dedc3cd044098"),
                    new PartDigest("synthetic_lorom_24mbit_0kb.5", "3b8537ec63338bf2a8d4c26a55eee741f6a03b00"),
                    new PartDigest("synthetic_lorom_24mbit_0kb.6", "48b22440572c75b65d58ac7ef89f8df73cb477d8")
            )),
            Map.entry("lorom-24|SWC", List.of(
                    new PartDigest("synthetic_lorom_24mbit_0kb.1", "c1b398f6a75785c6644772fb4a57f5343fb4920c"),
                    new PartDigest("synthetic_lorom_24mbit_0kb.2", "a4f3a3e3e1492f8c9975e2d255df5465980c75b8"),
                    new PartDigest("synthetic_lorom_24mbit_0kb.3", "d0765eeebd1bdfd0e6a8d1a9436d91783d71eb34"),
                    new PartDigest("synthetic_lorom_24mbit_0kb.4", "eab092ec63916cc3ddb8b40c7f4cf1ce21e3586f"),
                    new PartDigest("synthetic_lorom_24mbit_0kb.5", "8795795be6ea55c5ad78ac6d379f6d2c22f785e4"),
                    new PartDigest("synthetic_lorom_24mbit_0kb.6", "dc2da2cd012b9d6a54d948e7e9a34bcc8f687150")
            )),
            Map.entry("lorom-24|UFO", List.of(
                    new PartDigest("synthetic_lorom_24mbit_0kb.1gm", "15139d74311685fda39b6d826c06e82edc1cbfc4"),
                    new PartDigest("synthetic_lorom_24mbit_0kb.2gm", "da630c27e41e399b82700ac2309334733bd6356e"),
                    new PartDigest("synthetic_lorom_24mbit_0kb.3gm", "55c1647396bd5706ee210500b20169d81b528fbd"),
                    new PartDigest("synthetic_lorom_24mbit_0kb.4gm", "4e74fa40aea447fcb31eb1911ae6d4c3c890b50f"),
                    new PartDigest("synthetic_lorom_24mbit_0kb.5gm", "240aee3e176b912d912d9280044bb660abc74eb2"),
                    new PartDigest("synthetic_lorom_24mbit_0kb.6gm", "8013778b5e4fe54544cba89d70b827cc6d0122fc")
            )),
            Map.entry("lorom-32|FIG", List.of(
                    new PartDigest("synthetic_lorom_32mbit_0kb.1", "90688760aaba0bd99abbe68a03a138cac6cdc052"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.2", "5d79c2db0c2b7f47d6901bfd066011ae5337b65c"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.3", "eba990f3ac29cbc1f0f21eb706dde4057032f60b"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.4", "20ec76de6adca3acbaba7751fe19ac6b59f9a2a7"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.5", "36a4245aa3cdd5a1b1bfef24e40297b5d5794995"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.6", "6b7cc0fecc202166c785bdff2ded00e63d1993ce"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.7", "70efc8b7aeadd0adc38f503a2275c4d948ec21eb"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.8", "aed1d6539b67679ec88d27657712d1fcb2b220d0")
            )),
            Map.entry("lorom-32|SWC", List.of(
                    new PartDigest("synthetic_lorom_32mbit_0kb.1", "09871060df9ce4a6dd577cc97da10a868d74f91f"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.2", "db103f0c838b07e7122d9dabb0f466f9e993a2c2"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.3", "9324d2103bf5fc427974ed0ff107ad331ca4e034"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.4", "3646390baa35e5208ea667b038b2d87495e76e7a"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.5", "16786ae6629c122b7aad263175c4a229aa425c21"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.6", "922a42c71aa9598a3bdac387cdfdc2bedb66a41f"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.7", "76a004e10ae94f8730077992ad5215b6c32f8fe2"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.8", "ee0a09e335a380f9a4574d81158de183aefe7e24")
            )),
            Map.entry("lorom-32|UFO", List.of(
                    new PartDigest("synthetic_lorom_32mbit_0kb.1gm", "1f1cffffca29d92304a85fdcad966a82931c075c"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.2gm", "d0e68a6814206601dfb269def0f62cdb7cccb656"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.3gm", "60d4eff0cb8463874214adf67abc05df629a07b0"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.4gm", "184b01b094fecbe96b357ace721f2dde7a97c311"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.5gm", "716a546e78172d837d245242144ffc6b1e9878f8"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.6gm", "bcfe923c48ce405b5e4c94d0e75546199e779e67"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.7gm", "83a9882c2e57516a0603b90336da7ea6f375ed71"),
                    new PartDigest("synthetic_lorom_32mbit_0kb.8gm", "3adb6718ff9ffc191b8f428fa325491bf024d15d")
            )),
            Map.entry("real-chrono-trigger-32|FIG", List.of(
                    new PartDigest("Chrono Trigger (USA).1", "9475152c9ecc26bad5d87e91f0adab53fe4d8954"),
                    new PartDigest("Chrono Trigger (USA).2", "98e48b85e64756baeacff3c2110e10db34364c3b"),
                    new PartDigest("Chrono Trigger (USA).3", "c3181aeae77947a6fcf664b4278e1f1dbb6c1945"),
                    new PartDigest("Chrono Trigger (USA).4", "3c82717a36b560c069036657ba0cc8f842822b48"),
                    new PartDigest("Chrono Trigger (USA).5", "420b57179f348e4888768ae4bba963e3663c18e4"),
                    new PartDigest("Chrono Trigger (USA).6", "1a1e30120f030ce786ee85c3f25009be922ee242"),
                    new PartDigest("Chrono Trigger (USA).7", "67f30b376e6127592ea43cf7f63c696aa3eb28c5"),
                    new PartDigest("Chrono Trigger (USA).8", "4704b6b6c0f9236ba233b21cdd145dbd3188d936")
            )),
            Map.entry("real-chrono-trigger-32|SWC", List.of(
                    new PartDigest("Chrono Trigger (USA).1", "295df1ed70e712b432aa49d331cf1845f012f146"),
                    new PartDigest("Chrono Trigger (USA).2", "453571a9a0125291b375e0ca8fc3c0c1b95870a9"),
                    new PartDigest("Chrono Trigger (USA).3", "453fb84691ba7bca301a458be32e17aabb90a2b2"),
                    new PartDigest("Chrono Trigger (USA).4", "312d41148bffd2ccaaded1ca7428b54d1964485d"),
                    new PartDigest("Chrono Trigger (USA).5", "efffcfffd0afc57fdee214dc81dfa65d5639fbe6"),
                    new PartDigest("Chrono Trigger (USA).6", "f60b9733659837974a28668d195d98c75d8fadb8"),
                    new PartDigest("Chrono Trigger (USA).7", "e9b4f7179bf7ff68d74dbcb337db0407d73b2c7d"),
                    new PartDigest("Chrono Trigger (USA).8", "541d24d62ff4af2fbde3822022fa4dd87d19161b")
            )),
            Map.entry("real-chrono-trigger-32|UFO", List.of(
                    new PartDigest("Chrono Trigger (USA).1gm", "af85d512189fd003d5c7fff036f81b495907de49"),
                    new PartDigest("Chrono Trigger (USA).2gm", "687188c85383e723a8ff0bc207e0ec4ff0a4a3e6"),
                    new PartDigest("Chrono Trigger (USA).3gm", "a820e2c8a0cd028c1a2076c09656f5e773e54da9"),
                    new PartDigest("Chrono Trigger (USA).4gm", "f30276c3d8b1b80ccab169ec861bb85f9e046863"),
                    new PartDigest("Chrono Trigger (USA).5gm", "5d6e5c6687b42d0ebfcb471fe6772124bdd8c8b4"),
                    new PartDigest("Chrono Trigger (USA).6gm", "5622e5d5b45fc90332d2da680ef410045549abf9"),
                    new PartDigest("Chrono Trigger (USA).7gm", "0b7093debf5fc4eb1bc181890e8c6535381ac937"),
                    new PartDigest("Chrono Trigger (USA).8gm", "e10923f3f39461bef5a88b844bed3930553be6e3")
            )),
            Map.entry("real-super-mario-world-4|FIG", List.of(
                    new PartDigest("Super Mario World (USA).1", "98adce3f4c4754d531fc4d527f5197739c735d9a")
            )),
            Map.entry("real-super-mario-world-4|SWC", List.of(
                    new PartDigest("Super Mario World (USA).1", "ec81dc52ec209a14fb4fe7ed287cbcad47633809")
            )),
            Map.entry("real-super-mario-world-4|UFO", List.of(
                    new PartDigest("Super Mario World (USA).1gm", "f2c1721c1005acf89daad86d048f30105a11342c")
            )),
            Map.entry("real-super-bomberman-2-8|FIG", List.of(
                    new PartDigest("Super Bomberman 2 (USA).1", "9f011bb21345cfa6d8992b483a22c6836cd6d976"),
                    new PartDigest("Super Bomberman 2 (USA).2", "93569580402ad88ecaeb9020e446784eb66ee2f6")
            )),
            Map.entry("real-super-bomberman-2-8|SWC", List.of(
                    new PartDigest("Super Bomberman 2 (USA).1", "baf8553f6c87c9fb24d15af8b892b58c36211c17"),
                    new PartDigest("Super Bomberman 2 (USA).2", "fcd2541cdea9671c616725ccef8ac40d26be72ac")
            )),
            Map.entry("real-super-bomberman-2-8|UFO", List.of(
                    new PartDigest("Super Bomberman 2 (USA).1gm", "fa128697aecb315d4be55afebb0777b68023c8ae"),
                    new PartDigest("Super Bomberman 2 (USA).2gm", "c3506f0a1c279bd51627f96409465010054399b2")
            )),
            Map.entry("real-art-of-fighting-16|FIG", List.of(
                    new PartDigest("Art of Fighting (USA).1", "0d52677fe155ff0b2ea88d405d37e7daa31cc710"),
                    new PartDigest("Art of Fighting (USA).2", "193ff92c6eeb109e40fd72b51982af8f3c2a3855"),
                    new PartDigest("Art of Fighting (USA).3", "b714b938c7b75423936a895650a9003a55dd3743"),
                    new PartDigest("Art of Fighting (USA).4", "d9f313dc7a476b95f25c2f3491dc7c81044aa273")
            )),
            Map.entry("real-art-of-fighting-16|SWC", List.of(
                    new PartDigest("Art of Fighting (USA).1", "c5879c35b07ee9f10468b22b14be299feaa9390a"),
                    new PartDigest("Art of Fighting (USA).2", "b1ab2dd77c72d1d64120fbc37ab653201f91f763"),
                    new PartDigest("Art of Fighting (USA).3", "1325d55c950372195fae256946d9d24f3f3ab9db"),
                    new PartDigest("Art of Fighting (USA).4", "560162d84bb4d40d61c11c012657b68dc077b80a")
            )),
            Map.entry("real-art-of-fighting-16|UFO", List.of(
                    new PartDigest("Art of Fighting (USA).1gm", "23cee99c3986f64f54fcfde840a9f597380ef1de"),
                    new PartDigest("Art of Fighting (USA).2gm", "2994e08a1d122ab14ec01109c1715ecf7ffeb3a8"),
                    new PartDigest("Art of Fighting (USA).3gm", "3f1c52d86d43c2d8ff121654548868c03f17de8c"),
                    new PartDigest("Art of Fighting (USA).4gm", "8971f5f1142e951cb79a13363023a4142320555f")
            )),
            Map.entry("real-street-fighter-ii-turbo-20|FIG", List.of(
                    new PartDigest("Street Fighter II Turbo (USA) (Rev 1).1", "def6b30731d978455998afd209d3c27a590907c0"),
                    new PartDigest("Street Fighter II Turbo (USA) (Rev 1).2", "7fc523683363c6515ee84b851b4f8202454c7ada"),
                    new PartDigest("Street Fighter II Turbo (USA) (Rev 1).3", "011f5e9a9f7530f15591bbb1c60c9fab14ae035d"),
                    new PartDigest("Street Fighter II Turbo (USA) (Rev 1).4", "6a3232b6b35ca519fee374b48a3394ca2ab82b7e"),
                    new PartDigest("Street Fighter II Turbo (USA) (Rev 1).5", "ea46a269d2dc30c42eaaefa8dd3d2eb0b201d1b8")
            )),
            Map.entry("real-street-fighter-ii-turbo-20|SWC", List.of(
                    new PartDigest("Street Fighter II Turbo (USA) (Rev 1).1", "3ea73be3cd94c288dab0ad6d78f2d4423751f5af"),
                    new PartDigest("Street Fighter II Turbo (USA) (Rev 1).2", "f0a33b4840f124a0466a9257b5a5919404a79d24"),
                    new PartDigest("Street Fighter II Turbo (USA) (Rev 1).3", "28e0d0bd9d1919474bdc4f13f90a3aa04c2d9bd9"),
                    new PartDigest("Street Fighter II Turbo (USA) (Rev 1).4", "36ed506fc0c1a252cb179477989148913c563776"),
                    new PartDigest("Street Fighter II Turbo (USA) (Rev 1).5", "61505c64c8121e7481538d717825cc5718bbf8d7")
            )),
            Map.entry("real-street-fighter-ii-turbo-20|UFO", List.of(
                    new PartDigest("Street Fighter II Turbo (USA) (Rev 1).1gm", "d61076ef6d6d736de7422ed9a6766509b5825237"),
                    new PartDigest("Street Fighter II Turbo (USA) (Rev 1).2gm", "65e68d7a99ac3299242ce62850348d87969db4fa"),
                    new PartDigest("Street Fighter II Turbo (USA) (Rev 1).3gm", "4912eee1a0243232adc2f69189bce1f345d71417"),
                    new PartDigest("Street Fighter II Turbo (USA) (Rev 1).4gm", "b7e58268cfcec0ae9eb8c543d6512cd27cbec0e0"),
                    new PartDigest("Street Fighter II Turbo (USA) (Rev 1).5gm", "882323af03c619579fbbb5a30223b6f4e45974ab"),
                    new PartDigest("Street Fighter II Turbo (USA) (Rev 1).6gm", "8736d00b7be226dc41013d2c82c27ccafd29c69b")
            )),
            Map.entry("real-breath-of-fire-12|FIG", List.of(
                    new PartDigest("Breath of Fire (USA).1", "bb84db37ec340f65eb0388fee7c3799c2983d481"),
                    new PartDigest("Breath of Fire (USA).2", "746a3fae240725249c88737e8758e841271dcb6e"),
                    new PartDigest("Breath of Fire (USA).3", "31621730b66a975bf5a7bbdd1087ff43cae3da9b")
            )),
            Map.entry("real-breath-of-fire-12|SWC", List.of(
                    new PartDigest("Breath of Fire (USA).1", "061e53b0004824d989201e3cbef8e152238ffa93"),
                    new PartDigest("Breath of Fire (USA).2", "5c9c29a87c14eee02ccb7ad62f8d17e72e02cc26"),
                    new PartDigest("Breath of Fire (USA).3", "87e493888859a1ec22d496741581b86b19e28b83")
            )),
            Map.entry("real-breath-of-fire-12|UFO", List.of(
                    new PartDigest("Breath of Fire (USA).1gm", "f803c5e7d2a40c8f0ee7901df31ef8a346bed332"),
                    new PartDigest("Breath of Fire (USA).2gm", "477914deb7bc0bbe9b3001705db4e7f760c2cf7a"),
                    new PartDigest("Breath of Fire (USA).3gm", "ad5121b6070ddb866c89a6d21ae43907fbb6e24c")
            )),
            Map.entry("real-actraiser-2-12|FIG", List.of(
                    new PartDigest("ActRaiser 2 (USA).1", "76b7e984fdacac0a199e135070c77998b411a419"),
                    new PartDigest("ActRaiser 2 (USA).2", "1a3b0a3ce3604ff104e00ffa01b91132af69ccd8"),
                    new PartDigest("ActRaiser 2 (USA).3", "880de8187987f5ce597408c97138bf8297eb956d")
            )),
            Map.entry("real-actraiser-2-12|SWC", List.of(
                    new PartDigest("ActRaiser 2 (USA).1", "5cfc920a11a50010446930408417de113de82219"),
                    new PartDigest("ActRaiser 2 (USA).2", "530346aac8c7089cc25f73e20d7fb0450bca6c34"),
                    new PartDigest("ActRaiser 2 (USA).3", "194c6e4d62b3540e3e56c6dfe1db2e31bf0ee8a9")
            )),
            Map.entry("real-actraiser-2-12|UFO", List.of(
                    new PartDigest("ActRaiser 2 (USA).1gm", "756964530f375166a0e9f92558da4da799274034"),
                    new PartDigest("ActRaiser 2 (USA).2gm", "cbe910cdaf409738175c93de6f3c32f746fff019"),
                    new PartDigest("ActRaiser 2 (USA).3gm", "c575cbf1130ed690ba6b8d510ca4ad959be63a6e"),
                    new PartDigest("ActRaiser 2 (USA).4gm", "b19b6ccafcb76fec30946c201ff96564c20e7da1")
            ))
    );

    private static final Map<String, String> REJECTIONS = Map.ofEntries(
            Map.entry("exhirom-40|FIG", "ROM needs 10 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("exhirom-40|SWC", "ROM needs 10 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("exhirom-40|UFO", "UFO hardware does not support HiROM > 32Mbit: ROM is 40 Mbit"),
            Map.entry("exhirom-48|FIG", "ROM needs 12 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("exhirom-48|SWC", "ROM needs 12 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("exhirom-48|UFO", "UFO hardware does not support HiROM > 32Mbit: ROM is 48 Mbit"),
            Map.entry("exhirom-64|FIG", "ROM needs 16 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("exhirom-64|SWC", "ROM needs 16 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("exhirom-64|UFO", "UFO hardware does not support HiROM > 32Mbit: ROM is 64 Mbit"),
            Map.entry("lorom-96|FIG", "ROM needs 24 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("lorom-96|SWC", "ROM needs 24 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("lorom-96|UFO", "ROM needs 24 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-tales-of-phantasia-lcase-48|FIG", "ROM needs 12 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-tales-of-phantasia-lcase-48|SWC", "ROM needs 12 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-tales-of-phantasia-lcase-48|UFO", "UFO hardware does not support HiROM > 32Mbit: ROM is 48 Mbit"),
            Map.entry("real-bahamut-lagoon-near-64|FIG", "ROM needs 16 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-bahamut-lagoon-near-64|SWC", "ROM needs 16 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-bahamut-lagoon-near-64|UFO", "UFO hardware does not support HiROM > 32Mbit: ROM is 64 Mbit"),
            Map.entry("real-trials-of-mana-48|FIG", "ROM needs 12 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-trials-of-mana-48|SWC", "ROM needs 12 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-trials-of-mana-48|UFO", "UFO hardware does not support HiROM > 32Mbit: ROM is 48 Mbit"),
            Map.entry("real-dq3-rod-merida|FIG", "ROM needs 12 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-dq3-rod-merida|SWC", "ROM needs 12 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-dq3-rod-merida|UFO", "UFO hardware does not support HiROM > 32Mbit: ROM is 48 Mbit"),
            Map.entry("real-tokimeki-memorial|FIG", "ROM needs 16 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-tokimeki-memorial|SWC", "ROM needs 16 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-tokimeki-memorial|UFO", "ROM needs 16 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-wizardry-vi|FIG", "ROM needs 12 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-wizardry-vi|SWC", "ROM needs 12 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-wizardry-vi|UFO", "ROM needs 12 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-daikaijuu-monogatari-2|FIG", "ROM needs 11 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-daikaijuu-monogatari-2|SWC", "ROM needs 11 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-daikaijuu-monogatari-2|UFO", "UFO hardware does not support HiROM > 32Mbit: ROM is 44 Mbit"),
            Map.entry("real-star-ocean-neviksti-96|FIG", "ROM needs 24 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-star-ocean-neviksti-96|SWC", "ROM needs 24 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-star-ocean-neviksti-96|UFO", "ROM needs 24 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-sf96sfa2-body-as-sfc|FIG", "ROM needs 24 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-sf96sfa2-body-as-sfc|SWC", "ROM needs 24 parts of 4 Mbit; at most 9 parts (36 Mbit) fit"),
            Map.entry("real-sf96sfa2-body-as-sfc|UFO", "ROM needs 24 parts of 4 Mbit; at most 9 parts (36 Mbit) fit")
    );
    // GENERATED-END

    private CrossFormatExpectations() {
    }

    public static String key(String rowId, CopierFormat format) {
        return rowId + "|" + format.name();
    }

    public static Result expected(String rowId, CopierFormat format) {
        String key = key(rowId, format);
        String rejection = REJECTIONS.get(key);
        if (rejection != null) {
            return new Rejected(rejection);
        }
        List<PartDigest> parts = DIGESTS.get(key);
        if (parts == null) {
            throw new IllegalStateException("No committed expectation for " + key + "; run CrossFormatStabilityTest#regenerate");
        }
        return new Converted(parts);
    }
}
