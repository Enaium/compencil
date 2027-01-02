#pragma clang diagnostic ignored "-Wmissing-prototypes"

#include <metal_stdlib>
#include <simd/simd.h>

using namespace metal;

// Implementation of the GLSL mod() function, which is slightly different than Metal fmod()
template<typename Tx, typename Ty>
inline Tx mod(Tx x, Ty y)
{
    return x - y * floor(x / y);
}

struct main0_out
{
    float4 m_808 [[color(0)]];
};

struct main0_in
{
    float2 m_65 [[user(locn0)]];
    float4 m_68 [[user(locn1), flat]];
    float4 m_87 [[user(locn2), flat]];
    float4 m_809 [[user(locn3), flat]];
    float4 m_96 [[user(locn4), flat]];
    float4 m_146 [[user(locn5), flat]];
};

fragment main0_out main0(main0_in in [[stage_in]], texture2d<float> _57 [[texture(0)]], texture2d<float> _281 [[texture(1)]], sampler _57Smplr [[sampler(0)]], sampler _281Smplr [[sampler(1)]])
{
    main0_out out = {};
    float2 _93 = mix(in.m_87.xy, in.m_87.zw, fast::clamp((in.m_65 - in.m_68.xy) / fast::max(in.m_68.zw - in.m_68.xy, float2(9.9999997473787516355514526367188e-05)), float2(0.0), float2(1.0)));
    bool _106 = in.m_96.x >= 128.0;
    float _1784;
    if (_106)
    {
        _1784 = in.m_96.x - 128.0;
    }
    else
    {
        _1784 = in.m_96.x;
    }
    bool _115 = _1784 >= 64.0;
    float _1785;
    if (_115)
    {
        _1785 = _1784 - 64.0;
    }
    else
    {
        _1785 = _1784;
    }
    int _128 = int(floor((_1785 * 0.0625) + 0.001000000047497451305389404296875));
    int _138 = int((_1785 - float(_128 * 16)) + 0.5);
    bool _152 = _138 == 5;
    bool _155 = _138 == 6;
    bool _159 = _138 == 7;
    bool _163 = _138 == 8;
    bool _167 = _138 == 9;
    bool _168 = (((_152 || _155) || _159) || _163) || _167;
    float2 _1791;
    float _1906;
    if (_168)
    {
        float _1787;
        if (_152)
        {
            float2 _190 = float2(in.m_96.w, in.m_146.x) - in.m_96.yz;
            _1787 = fast::clamp(dot((in.m_65 / float2(fast::max(in.m_146.y, 9.9999997473787516355514526367188e-05))) - in.m_96.yz, _190) / fast::max(dot(_190, _190), 9.9999997473787516355514526367188e-05), 0.0, 1.0);
        }
        else
        {
            float _1788;
            if (_155)
            {
                _1788 = fast::clamp((in.m_65.y - in.m_68.y) / fast::max(in.m_68.w - in.m_68.y, 9.9999997473787516355514526367188e-05), 0.0, 1.0);
            }
            else
            {
                float _1789;
                if (_159)
                {
                    _1789 = fast::clamp((in.m_65.x - in.m_68.x) / fast::max(in.m_68.z - in.m_68.x, 9.9999997473787516355514526367188e-05), 0.0, 1.0);
                }
                else
                {
                    float _1790;
                    if (_163)
                    {
                        _1790 = fast::clamp(length(in.m_65 - in.m_96.yz) / fast::max(in.m_96.w, 9.9999997473787516355514526367188e-05), 0.0, 1.0);
                    }
                    else
                    {
                        _1790 = 0.0;
                    }
                    _1789 = _1790;
                }
                _1788 = _1789;
            }
            _1787 = _1788;
        }
        float _265 = _1787 * 1023.0;
        int _269 = int(floor(_265));
        float4 _300 = mix(_281.read(uint2(int2(_269, 0)), 0), _281.read(uint2(int2(min((_269 + 1), 1023), 0)), 0), float4(_265 - float(_269)));
        _1906 = ((floor((_300.z * 255.0) + 0.5) * 256.0) + floor((_300.w * 255.0) + 0.5)) * 0.00097657740116119384765625;
        _1791 = float2(((floor((_300.x * 255.0) + 0.5) * 256.0) + floor((_300.y * 255.0) + 0.5)) * 0.00097657740116119384765625);
    }
    else
    {
        float2 _1792;
        if (_138 == 1)
        {
            float2 _353 = float2(in.m_96.w, in.m_146.x) - in.m_96.yz;
            float _357 = fast::max(in.m_146.w, 9.9999997473787516355514526367188e-05);
            _1792 = float2(mix(in.m_146.y, in.m_146.z, fast::clamp(dot((in.m_65 / float2(_357)) - in.m_96.yz, _353) / fast::max(dot(_353, _353), 9.9999997473787516355514526367188e-05), 0.0, 1.0)) * _357);
        }
        else
        {
            bool _384 = _138 == 2;
            float2 _1793;
            if (_384 || (_138 == 3))
            {
                float _1786;
                if (_384)
                {
                    _1786 = (in.m_65.y - in.m_68.y) / fast::max(in.m_68.w - in.m_68.y, 9.9999997473787516355514526367188e-05);
                }
                else
                {
                    _1786 = (in.m_65.x - in.m_68.x) / fast::max(in.m_68.z - in.m_68.x, 9.9999997473787516355514526367188e-05);
                }
                _1793 = float2(mix(in.m_96.y, in.m_96.z, fast::clamp((_1786 - in.m_146.x) / fast::max(in.m_146.y - in.m_146.x, 9.9999997473787516355514526367188e-05), 0.0, 1.0)) * in.m_96.w);
            }
            else
            {
                float2 _1794;
                if (_138 == 4)
                {
                    _1794 = float2(mix(in.m_146.x, in.m_146.y, fast::clamp(((length(in.m_65 - in.m_96.yz) / fast::max(in.m_96.w, 9.9999997473787516355514526367188e-05)) - in.m_146.z) / fast::max(in.m_146.w - in.m_146.z, 9.9999997473787516355514526367188e-05), 0.0, 1.0)));
                }
                else
                {
                    _1794 = abs(in.m_96.yz);
                }
                _1793 = _1794;
            }
            _1792 = _1793;
        }
        _1906 = 0.0;
        _1791 = _1792;
    }
    float2 _488 = fast::clamp(_1791, float2(9.9999997473787516355514526367188e-05), float2(64.0));
    float2 _495 = float2(1.0) / float2(int2(_57.get_width(), _57.get_height()));
    float4 _1895;
    if ((_138 == 0) || _167)
    {
        float2 _506 = _495 * _488;
        bool _894 = _128 == 1;
        float2 _1861;
        if (_894)
        {
            _1861 = fract(_93);
        }
        else
        {
            float2 _1862;
            if (_128 == 2)
            {
                float2 _914 = mod(_93, float2(2.0));
                _1862 = mix(_914, float2(2.0) - _914, step(float2(1.0), _914));
            }
            else
            {
                _1862 = _93;
            }
            _1861 = _1862;
        }
        float4 _908 = _57.sample(_57Smplr, _1861);
        float _517 = _506.x;
        float2 _518 = float2(_517, 0.0);
        float2 _519 = _93 + _518;
        float2 _1863;
        if (_894)
        {
            _1863 = fract(_519);
        }
        else
        {
            float2 _1864;
            if (_128 == 2)
            {
                float2 _947 = mod(_519, float2(2.0));
                _1864 = mix(_947, float2(2.0) - _947, step(float2(1.0), _947));
            }
            else
            {
                _1864 = _519;
            }
            _1863 = _1864;
        }
        float4 _941 = _57.sample(_57Smplr, _1863);
        float2 _532 = _93 - _518;
        float2 _1867;
        if (_894)
        {
            _1867 = fract(_532);
        }
        else
        {
            float2 _1868;
            if (_128 == 2)
            {
                float2 _980 = mod(_532, float2(2.0));
                _1868 = mix(_980, float2(2.0) - _980, step(float2(1.0), _980));
            }
            else
            {
                _1868 = _532;
            }
            _1867 = _1868;
        }
        float4 _974 = _57.sample(_57Smplr, _1867);
        float _542 = _506.y;
        float2 _543 = float2(0.0, _542);
        float2 _544 = _93 + _543;
        float2 _1871;
        if (_894)
        {
            _1871 = fract(_544);
        }
        else
        {
            float2 _1872;
            if (_128 == 2)
            {
                float2 _1013 = mod(_544, float2(2.0));
                _1872 = mix(_1013, float2(2.0) - _1013, step(float2(1.0), _1013));
            }
            else
            {
                _1872 = _544;
            }
            _1871 = _1872;
        }
        float4 _1007 = _57.sample(_57Smplr, _1871);
        float2 _556 = _93 - _543;
        float2 _1875;
        if (_894)
        {
            _1875 = fract(_556);
        }
        else
        {
            float2 _1876;
            if (_128 == 2)
            {
                float2 _1046 = mod(_556, float2(2.0));
                _1876 = mix(_1046, float2(2.0) - _1046, step(float2(1.0), _1046));
            }
            else
            {
                _1876 = _556;
            }
            _1875 = _1876;
        }
        float4 _1040 = _57.sample(_57Smplr, _1875);
        float2 _566 = _93 + _506;
        float2 _1879;
        if (_894)
        {
            _1879 = fract(_566);
        }
        else
        {
            float2 _1880;
            if (_128 == 2)
            {
                float2 _1079 = mod(_566, float2(2.0));
                _1880 = mix(_1079, float2(2.0) - _1079, step(float2(1.0), _1079));
            }
            else
            {
                _1880 = _566;
            }
            _1879 = _1880;
        }
        float4 _1073 = _57.sample(_57Smplr, _1879);
        float2 _577 = _93 - _506;
        float2 _1883;
        if (_894)
        {
            _1883 = fract(_577);
        }
        else
        {
            float2 _1884;
            if (_128 == 2)
            {
                float2 _1112 = mod(_577, float2(2.0));
                _1884 = mix(_1112, float2(2.0) - _1112, step(float2(1.0), _1112));
            }
            else
            {
                _1884 = _577;
            }
            _1883 = _1884;
        }
        float4 _1106 = _57.sample(_57Smplr, _1883);
        float2 _592 = _93 + float2(_517, -_542);
        float2 _1887;
        if (_894)
        {
            _1887 = fract(_592);
        }
        else
        {
            float2 _1888;
            if (_128 == 2)
            {
                float2 _1145 = mod(_592, float2(2.0));
                _1888 = mix(_1145, float2(2.0) - _1145, step(float2(1.0), _1145));
            }
            else
            {
                _1888 = _592;
            }
            _1887 = _1888;
        }
        float4 _1139 = _57.sample(_57Smplr, _1887);
        float2 _607 = _93 + float2(-_517, _542);
        float2 _1891;
        if (_894)
        {
            _1891 = fract(_607);
        }
        else
        {
            float2 _1892;
            if (_128 == 2)
            {
                float2 _1178 = mod(_607, float2(2.0));
                _1892 = mix(_1178, float2(2.0) - _1178, step(float2(1.0), _1178));
            }
            else
            {
                _1892 = _607;
            }
            _1891 = _1892;
        }
        _1895 = ((((((((_908 * 0.25) + (_941 * 0.125)) + (_974 * 0.125)) + (_1007 * 0.125)) + (_1040 * 0.125)) + (_1073 * 0.0625)) + (_1106 * 0.0625)) + (_1139 * 0.0625)) + (_57.sample(_57Smplr, _1891) * 0.0625);
    }
    else
    {
        float2 _627 = (select(float2(0.25, 0.0), float2(0.0, 0.25), bool2(_115)) * _488) * _495;
        bool _1191 = _128 == 1;
        float2 _1795;
        if (_1191)
        {
            _1795 = fract(_93);
        }
        else
        {
            float2 _1796;
            if (_128 == 2)
            {
                float2 _1211 = mod(_93, float2(2.0));
                _1796 = mix(_1211, float2(2.0) - _1211, step(float2(1.0), _1211));
            }
            else
            {
                _1796 = _93;
            }
            _1795 = _1796;
        }
        float4 _1205 = _57.sample(_57Smplr, _1795);
        float2 _637 = _93 + _627;
        float2 _1797;
        if (_1191)
        {
            _1797 = fract(_637);
        }
        else
        {
            float2 _1798;
            if (_128 == 2)
            {
                float2 _1244 = mod(_637, float2(2.0));
                _1798 = mix(_1244, float2(2.0) - _1244, step(float2(1.0), _1244));
            }
            else
            {
                _1798 = _637;
            }
            _1797 = _1798;
        }
        float4 _1238 = _57.sample(_57Smplr, _1797);
        float2 _644 = _93 - _627;
        float2 _1799;
        if (_1191)
        {
            _1799 = fract(_644);
        }
        else
        {
            float2 _1800;
            if (_128 == 2)
            {
                float2 _1277 = mod(_644, float2(2.0));
                _1800 = mix(_1277, float2(2.0) - _1277, step(float2(1.0), _1277));
            }
            else
            {
                _1800 = _644;
            }
            _1799 = _1800;
        }
        float4 _1271 = _57.sample(_57Smplr, _1799);
        float2 _656 = _627 * 2.0;
        float2 _657 = _93 + _656;
        float2 _1805;
        if (_1191)
        {
            _1805 = fract(_657);
        }
        else
        {
            float2 _1806;
            if (_128 == 2)
            {
                float2 _1310 = mod(_657, float2(2.0));
                _1806 = mix(_1310, float2(2.0) - _1310, step(float2(1.0), _1310));
            }
            else
            {
                _1806 = _657;
            }
            _1805 = _1806;
        }
        float4 _1304 = _57.sample(_57Smplr, _1805);
        float2 _665 = _93 - _656;
        float2 _1807;
        if (_1191)
        {
            _1807 = fract(_665);
        }
        else
        {
            float2 _1808;
            if (_128 == 2)
            {
                float2 _1343 = mod(_665, float2(2.0));
                _1808 = mix(_1343, float2(2.0) - _1343, step(float2(1.0), _1343));
            }
            else
            {
                _1808 = _665;
            }
            _1807 = _1808;
        }
        float4 _1337 = _57.sample(_57Smplr, _1807);
        float2 _678 = _627 * 3.0;
        float2 _679 = _93 + _678;
        float2 _1813;
        if (_1191)
        {
            _1813 = fract(_679);
        }
        else
        {
            float2 _1814;
            if (_128 == 2)
            {
                float2 _1376 = mod(_679, float2(2.0));
                _1814 = mix(_1376, float2(2.0) - _1376, step(float2(1.0), _1376));
            }
            else
            {
                _1814 = _679;
            }
            _1813 = _1814;
        }
        float4 _1370 = _57.sample(_57Smplr, _1813);
        float2 _687 = _93 - _678;
        float2 _1815;
        if (_1191)
        {
            _1815 = fract(_687);
        }
        else
        {
            float2 _1816;
            if (_128 == 2)
            {
                float2 _1409 = mod(_687, float2(2.0));
                _1816 = mix(_1409, float2(2.0) - _1409, step(float2(1.0), _1409));
            }
            else
            {
                _1816 = _687;
            }
            _1815 = _1816;
        }
        float4 _1403 = _57.sample(_57Smplr, _1815);
        float2 _700 = _627 * 4.0;
        float2 _701 = _93 + _700;
        float2 _1821;
        if (_1191)
        {
            _1821 = fract(_701);
        }
        else
        {
            float2 _1822;
            if (_128 == 2)
            {
                float2 _1442 = mod(_701, float2(2.0));
                _1822 = mix(_1442, float2(2.0) - _1442, step(float2(1.0), _1442));
            }
            else
            {
                _1822 = _701;
            }
            _1821 = _1822;
        }
        float4 _1436 = _57.sample(_57Smplr, _1821);
        float2 _709 = _93 - _700;
        float2 _1823;
        if (_1191)
        {
            _1823 = fract(_709);
        }
        else
        {
            float2 _1824;
            if (_128 == 2)
            {
                float2 _1475 = mod(_709, float2(2.0));
                _1824 = mix(_1475, float2(2.0) - _1475, step(float2(1.0), _1475));
            }
            else
            {
                _1824 = _709;
            }
            _1823 = _1824;
        }
        float4 _1469 = _57.sample(_57Smplr, _1823);
        float2 _722 = _627 * 5.0;
        float2 _723 = _93 + _722;
        float2 _1829;
        if (_1191)
        {
            _1829 = fract(_723);
        }
        else
        {
            float2 _1830;
            if (_128 == 2)
            {
                float2 _1508 = mod(_723, float2(2.0));
                _1830 = mix(_1508, float2(2.0) - _1508, step(float2(1.0), _1508));
            }
            else
            {
                _1830 = _723;
            }
            _1829 = _1830;
        }
        float4 _1502 = _57.sample(_57Smplr, _1829);
        float2 _731 = _93 - _722;
        float2 _1831;
        if (_1191)
        {
            _1831 = fract(_731);
        }
        else
        {
            float2 _1832;
            if (_128 == 2)
            {
                float2 _1541 = mod(_731, float2(2.0));
                _1832 = mix(_1541, float2(2.0) - _1541, step(float2(1.0), _1541));
            }
            else
            {
                _1832 = _731;
            }
            _1831 = _1832;
        }
        float4 _1535 = _57.sample(_57Smplr, _1831);
        float2 _744 = _627 * 6.0;
        float2 _745 = _93 + _744;
        float2 _1837;
        if (_1191)
        {
            _1837 = fract(_745);
        }
        else
        {
            float2 _1838;
            if (_128 == 2)
            {
                float2 _1574 = mod(_745, float2(2.0));
                _1838 = mix(_1574, float2(2.0) - _1574, step(float2(1.0), _1574));
            }
            else
            {
                _1838 = _745;
            }
            _1837 = _1838;
        }
        float4 _1568 = _57.sample(_57Smplr, _1837);
        float2 _753 = _93 - _744;
        float2 _1839;
        if (_1191)
        {
            _1839 = fract(_753);
        }
        else
        {
            float2 _1840;
            if (_128 == 2)
            {
                float2 _1607 = mod(_753, float2(2.0));
                _1840 = mix(_1607, float2(2.0) - _1607, step(float2(1.0), _1607));
            }
            else
            {
                _1840 = _753;
            }
            _1839 = _1840;
        }
        float4 _1601 = _57.sample(_57Smplr, _1839);
        float2 _766 = _627 * 7.0;
        float2 _767 = _93 + _766;
        float2 _1845;
        if (_1191)
        {
            _1845 = fract(_767);
        }
        else
        {
            float2 _1846;
            if (_128 == 2)
            {
                float2 _1640 = mod(_767, float2(2.0));
                _1846 = mix(_1640, float2(2.0) - _1640, step(float2(1.0), _1640));
            }
            else
            {
                _1846 = _767;
            }
            _1845 = _1846;
        }
        float4 _1634 = _57.sample(_57Smplr, _1845);
        float2 _775 = _93 - _766;
        float2 _1847;
        if (_1191)
        {
            _1847 = fract(_775);
        }
        else
        {
            float2 _1848;
            if (_128 == 2)
            {
                float2 _1673 = mod(_775, float2(2.0));
                _1848 = mix(_1673, float2(2.0) - _1673, step(float2(1.0), _1673));
            }
            else
            {
                _1848 = _775;
            }
            _1847 = _1848;
        }
        float4 _1667 = _57.sample(_57Smplr, _1847);
        float2 _788 = _627 * 8.0;
        float2 _789 = _93 + _788;
        float2 _1853;
        if (_1191)
        {
            _1853 = fract(_789);
        }
        else
        {
            float2 _1854;
            if (_128 == 2)
            {
                float2 _1706 = mod(_789, float2(2.0));
                _1854 = mix(_1706, float2(2.0) - _1706, step(float2(1.0), _1706));
            }
            else
            {
                _1854 = _789;
            }
            _1853 = _1854;
        }
        float4 _1700 = _57.sample(_57Smplr, _1853);
        float2 _797 = _93 - _788;
        float2 _1855;
        if (_1191)
        {
            _1855 = fract(_797);
        }
        else
        {
            float2 _1856;
            if (_128 == 2)
            {
                float2 _1739 = mod(_797, float2(2.0));
                _1856 = mix(_1739, float2(2.0) - _1739, step(float2(1.0), _1739));
            }
            else
            {
                _1856 = _797;
            }
            _1855 = _1856;
        }
        _1895 = ((((((((_1205 * 0.10315261781215667724609375) + ((_1238 + _1271) * 0.099978946149349212646484375)) + ((_1304 + _1337) * 0.09103186428546905517578125)) + ((_1370 + _1403) * 0.07786367833614349365234375)) + ((_1436 + _1469) * 0.06256522238254547119140625)) + ((_1502 + _1535) * 0.04722671210765838623046875)) + ((_1568 + _1601) * 0.033488750457763671875)) + ((_1634 + _1667) * 0.02230831794440746307373046875)) + ((_1700 + _57.sample(_57Smplr, _1855)) * 0.013960189186036586761474609375);
    }
    out.m_808 = float4(in.m_809.xyz * _1895.xyz, in.m_809.w * _1895.w);
    if ((_106 && _168) && (_1906 > 0.0))
    {
        int2 _836 = int2(floor(in.m_65));
        uint _849 = (uint(_836.x) * 374761393u) + (uint(_836.y) * 668265263u);
        uint _856 = (_849 ^ (_849 >> 13u)) * 1274126177u;
        out.m_808 = float4(fast::clamp(out.m_808.xyz + float3(((((float((_856 ^ (_856 >> 16u)) & 255u) * 0.0039215688593685626983642578125) - 0.5) * _1906) * 0.0039215688593685626983642578125) * out.m_808.w), float3(0.0), float3(1.0)), out.m_808.w);
    }
    return out;
}

