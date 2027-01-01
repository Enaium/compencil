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
    float4 m_613 [[color(0)]];
};

struct main0_in
{
    float2 m_65 [[user(locn0)]];
    float4 m_68 [[user(locn1), flat]];
    float4 m_87 [[user(locn2), flat]];
    float4 m_614 [[user(locn3), flat]];
    float4 m_96 [[user(locn4), flat]];
    float4 m_137 [[user(locn5), flat]];
};

fragment main0_out main0(main0_in in [[stage_in]], texture2d<float> _57 [[texture(0)]], sampler _57Smplr [[sampler(0)]])
{
    main0_out out = {};
    float2 _93 = mix(in.m_87.xy, in.m_87.zw, fast::clamp((in.m_65 - in.m_68.xy) / fast::max(in.m_68.zw - in.m_68.xy, float2(9.9999997473787516355514526367188e-05)), float2(0.0), float2(1.0)));
    bool _106 = in.m_96.x >= 64.0;
    float _1513;
    if (_106)
    {
        _1513 = in.m_96.x - 64.0;
    }
    else
    {
        _1513 = in.m_96.x;
    }
    int _119 = int(floor((_1513 * 0.0625) + 0.001000000047497451305389404296875));
    int _129 = int((_1513 - float(_119 * 16)) + 0.5);
    float2 _1515;
    if (_129 == 1)
    {
        float2 _156 = float2(in.m_96.w, in.m_137.x) - in.m_96.yz;
        float _161 = fast::max(in.m_137.w, 9.9999997473787516355514526367188e-05);
        _1515 = float2(mix(in.m_137.y, in.m_137.z, fast::clamp(dot((in.m_65 / float2(_161)) - in.m_96.yz, _156) / fast::max(dot(_156, _156), 9.9999997473787516355514526367188e-05), 0.0, 1.0)) * _161);
    }
    else
    {
        bool _190 = _129 == 2;
        float2 _1516;
        if (_190 || (_129 == 3))
        {
            float _1514;
            if (_190)
            {
                _1514 = (in.m_65.y - in.m_68.y) / fast::max(in.m_68.w - in.m_68.y, 9.9999997473787516355514526367188e-05);
            }
            else
            {
                _1514 = (in.m_65.x - in.m_68.x) / fast::max(in.m_68.z - in.m_68.x, 9.9999997473787516355514526367188e-05);
            }
            _1516 = float2(mix(in.m_96.y, in.m_96.z, fast::clamp((_1514 - in.m_137.x) / fast::max(in.m_137.y - in.m_137.x, 9.9999997473787516355514526367188e-05), 0.0, 1.0)) * in.m_96.w);
        }
        else
        {
            float2 _1517;
            if (_129 == 4)
            {
                _1517 = float2(mix(in.m_137.x, in.m_137.y, fast::clamp(((length(in.m_65 - in.m_96.yz) / fast::max(in.m_96.w, 9.9999997473787516355514526367188e-05)) - in.m_137.z) / fast::max(in.m_137.w - in.m_137.z, 9.9999997473787516355514526367188e-05), 0.0, 1.0)));
            }
            else
            {
                _1517 = abs(in.m_96.yz);
            }
            _1516 = _1517;
        }
        _1515 = _1516;
    }
    float2 _294 = fast::clamp(_1515, float2(9.9999997473787516355514526367188e-05), float2(64.0));
    float2 _303 = float2(1.0) / float2(int2(_57.get_width(), _57.get_height()));
    float4 _1618;
    if (_129 == 0)
    {
        float2 _311 = _303 * _294;
        bool _633 = _119 == 1;
        float2 _1584;
        if (_633)
        {
            _1584 = fract(_93);
        }
        else
        {
            float2 _1585;
            if (_119 == 2)
            {
                float2 _653 = mod(_93, float2(2.0));
                _1585 = mix(_653, float2(2.0) - _653, step(float2(1.0), _653));
            }
            else
            {
                _1585 = _93;
            }
            _1584 = _1585;
        }
        float4 _647 = _57.sample(_57Smplr, _1584);
        float _322 = _311.x;
        float2 _323 = float2(_322, 0.0);
        float2 _324 = _93 + _323;
        float2 _1586;
        if (_633)
        {
            _1586 = fract(_324);
        }
        else
        {
            float2 _1587;
            if (_119 == 2)
            {
                float2 _686 = mod(_324, float2(2.0));
                _1587 = mix(_686, float2(2.0) - _686, step(float2(1.0), _686));
            }
            else
            {
                _1587 = _324;
            }
            _1586 = _1587;
        }
        float4 _680 = _57.sample(_57Smplr, _1586);
        float2 _337 = _93 - _323;
        float2 _1590;
        if (_633)
        {
            _1590 = fract(_337);
        }
        else
        {
            float2 _1591;
            if (_119 == 2)
            {
                float2 _719 = mod(_337, float2(2.0));
                _1591 = mix(_719, float2(2.0) - _719, step(float2(1.0), _719));
            }
            else
            {
                _1591 = _337;
            }
            _1590 = _1591;
        }
        float4 _713 = _57.sample(_57Smplr, _1590);
        float _347 = _311.y;
        float2 _348 = float2(0.0, _347);
        float2 _349 = _93 + _348;
        float2 _1594;
        if (_633)
        {
            _1594 = fract(_349);
        }
        else
        {
            float2 _1595;
            if (_119 == 2)
            {
                float2 _752 = mod(_349, float2(2.0));
                _1595 = mix(_752, float2(2.0) - _752, step(float2(1.0), _752));
            }
            else
            {
                _1595 = _349;
            }
            _1594 = _1595;
        }
        float4 _746 = _57.sample(_57Smplr, _1594);
        float2 _361 = _93 - _348;
        float2 _1598;
        if (_633)
        {
            _1598 = fract(_361);
        }
        else
        {
            float2 _1599;
            if (_119 == 2)
            {
                float2 _785 = mod(_361, float2(2.0));
                _1599 = mix(_785, float2(2.0) - _785, step(float2(1.0), _785));
            }
            else
            {
                _1599 = _361;
            }
            _1598 = _1599;
        }
        float4 _779 = _57.sample(_57Smplr, _1598);
        float2 _371 = _93 + _311;
        float2 _1602;
        if (_633)
        {
            _1602 = fract(_371);
        }
        else
        {
            float2 _1603;
            if (_119 == 2)
            {
                float2 _818 = mod(_371, float2(2.0));
                _1603 = mix(_818, float2(2.0) - _818, step(float2(1.0), _818));
            }
            else
            {
                _1603 = _371;
            }
            _1602 = _1603;
        }
        float4 _812 = _57.sample(_57Smplr, _1602);
        float2 _382 = _93 - _311;
        float2 _1606;
        if (_633)
        {
            _1606 = fract(_382);
        }
        else
        {
            float2 _1607;
            if (_119 == 2)
            {
                float2 _851 = mod(_382, float2(2.0));
                _1607 = mix(_851, float2(2.0) - _851, step(float2(1.0), _851));
            }
            else
            {
                _1607 = _382;
            }
            _1606 = _1607;
        }
        float4 _845 = _57.sample(_57Smplr, _1606);
        float2 _397 = _93 + float2(_322, -_347);
        float2 _1610;
        if (_633)
        {
            _1610 = fract(_397);
        }
        else
        {
            float2 _1611;
            if (_119 == 2)
            {
                float2 _884 = mod(_397, float2(2.0));
                _1611 = mix(_884, float2(2.0) - _884, step(float2(1.0), _884));
            }
            else
            {
                _1611 = _397;
            }
            _1610 = _1611;
        }
        float4 _878 = _57.sample(_57Smplr, _1610);
        float2 _412 = _93 + float2(-_322, _347);
        float2 _1614;
        if (_633)
        {
            _1614 = fract(_412);
        }
        else
        {
            float2 _1615;
            if (_119 == 2)
            {
                float2 _917 = mod(_412, float2(2.0));
                _1615 = mix(_917, float2(2.0) - _917, step(float2(1.0), _917));
            }
            else
            {
                _1615 = _412;
            }
            _1614 = _1615;
        }
        _1618 = ((((((((_647 * 0.25) + (_680 * 0.125)) + (_713 * 0.125)) + (_746 * 0.125)) + (_779 * 0.125)) + (_812 * 0.0625)) + (_845 * 0.0625)) + (_878 * 0.0625)) + (_57.sample(_57Smplr, _1614) * 0.0625);
    }
    else
    {
        float2 _432 = (select(float2(0.25, 0.0), float2(0.0, 0.25), bool2(_106)) * _294) * _303;
        bool _930 = _119 == 1;
        float2 _1518;
        if (_930)
        {
            _1518 = fract(_93);
        }
        else
        {
            float2 _1519;
            if (_119 == 2)
            {
                float2 _950 = mod(_93, float2(2.0));
                _1519 = mix(_950, float2(2.0) - _950, step(float2(1.0), _950));
            }
            else
            {
                _1519 = _93;
            }
            _1518 = _1519;
        }
        float4 _944 = _57.sample(_57Smplr, _1518);
        float2 _442 = _93 + _432;
        float2 _1520;
        if (_930)
        {
            _1520 = fract(_442);
        }
        else
        {
            float2 _1521;
            if (_119 == 2)
            {
                float2 _983 = mod(_442, float2(2.0));
                _1521 = mix(_983, float2(2.0) - _983, step(float2(1.0), _983));
            }
            else
            {
                _1521 = _442;
            }
            _1520 = _1521;
        }
        float4 _977 = _57.sample(_57Smplr, _1520);
        float2 _449 = _93 - _432;
        float2 _1522;
        if (_930)
        {
            _1522 = fract(_449);
        }
        else
        {
            float2 _1523;
            if (_119 == 2)
            {
                float2 _1016 = mod(_449, float2(2.0));
                _1523 = mix(_1016, float2(2.0) - _1016, step(float2(1.0), _1016));
            }
            else
            {
                _1523 = _449;
            }
            _1522 = _1523;
        }
        float4 _1010 = _57.sample(_57Smplr, _1522);
        float2 _461 = _432 * 2.0;
        float2 _462 = _93 + _461;
        float2 _1528;
        if (_930)
        {
            _1528 = fract(_462);
        }
        else
        {
            float2 _1529;
            if (_119 == 2)
            {
                float2 _1049 = mod(_462, float2(2.0));
                _1529 = mix(_1049, float2(2.0) - _1049, step(float2(1.0), _1049));
            }
            else
            {
                _1529 = _462;
            }
            _1528 = _1529;
        }
        float4 _1043 = _57.sample(_57Smplr, _1528);
        float2 _470 = _93 - _461;
        float2 _1530;
        if (_930)
        {
            _1530 = fract(_470);
        }
        else
        {
            float2 _1531;
            if (_119 == 2)
            {
                float2 _1082 = mod(_470, float2(2.0));
                _1531 = mix(_1082, float2(2.0) - _1082, step(float2(1.0), _1082));
            }
            else
            {
                _1531 = _470;
            }
            _1530 = _1531;
        }
        float4 _1076 = _57.sample(_57Smplr, _1530);
        float2 _483 = _432 * 3.0;
        float2 _484 = _93 + _483;
        float2 _1536;
        if (_930)
        {
            _1536 = fract(_484);
        }
        else
        {
            float2 _1537;
            if (_119 == 2)
            {
                float2 _1115 = mod(_484, float2(2.0));
                _1537 = mix(_1115, float2(2.0) - _1115, step(float2(1.0), _1115));
            }
            else
            {
                _1537 = _484;
            }
            _1536 = _1537;
        }
        float4 _1109 = _57.sample(_57Smplr, _1536);
        float2 _492 = _93 - _483;
        float2 _1538;
        if (_930)
        {
            _1538 = fract(_492);
        }
        else
        {
            float2 _1539;
            if (_119 == 2)
            {
                float2 _1148 = mod(_492, float2(2.0));
                _1539 = mix(_1148, float2(2.0) - _1148, step(float2(1.0), _1148));
            }
            else
            {
                _1539 = _492;
            }
            _1538 = _1539;
        }
        float4 _1142 = _57.sample(_57Smplr, _1538);
        float2 _505 = _432 * 4.0;
        float2 _506 = _93 + _505;
        float2 _1544;
        if (_930)
        {
            _1544 = fract(_506);
        }
        else
        {
            float2 _1545;
            if (_119 == 2)
            {
                float2 _1181 = mod(_506, float2(2.0));
                _1545 = mix(_1181, float2(2.0) - _1181, step(float2(1.0), _1181));
            }
            else
            {
                _1545 = _506;
            }
            _1544 = _1545;
        }
        float4 _1175 = _57.sample(_57Smplr, _1544);
        float2 _514 = _93 - _505;
        float2 _1546;
        if (_930)
        {
            _1546 = fract(_514);
        }
        else
        {
            float2 _1547;
            if (_119 == 2)
            {
                float2 _1214 = mod(_514, float2(2.0));
                _1547 = mix(_1214, float2(2.0) - _1214, step(float2(1.0), _1214));
            }
            else
            {
                _1547 = _514;
            }
            _1546 = _1547;
        }
        float4 _1208 = _57.sample(_57Smplr, _1546);
        float2 _527 = _432 * 5.0;
        float2 _528 = _93 + _527;
        float2 _1552;
        if (_930)
        {
            _1552 = fract(_528);
        }
        else
        {
            float2 _1553;
            if (_119 == 2)
            {
                float2 _1247 = mod(_528, float2(2.0));
                _1553 = mix(_1247, float2(2.0) - _1247, step(float2(1.0), _1247));
            }
            else
            {
                _1553 = _528;
            }
            _1552 = _1553;
        }
        float4 _1241 = _57.sample(_57Smplr, _1552);
        float2 _536 = _93 - _527;
        float2 _1554;
        if (_930)
        {
            _1554 = fract(_536);
        }
        else
        {
            float2 _1555;
            if (_119 == 2)
            {
                float2 _1280 = mod(_536, float2(2.0));
                _1555 = mix(_1280, float2(2.0) - _1280, step(float2(1.0), _1280));
            }
            else
            {
                _1555 = _536;
            }
            _1554 = _1555;
        }
        float4 _1274 = _57.sample(_57Smplr, _1554);
        float2 _549 = _432 * 6.0;
        float2 _550 = _93 + _549;
        float2 _1560;
        if (_930)
        {
            _1560 = fract(_550);
        }
        else
        {
            float2 _1561;
            if (_119 == 2)
            {
                float2 _1313 = mod(_550, float2(2.0));
                _1561 = mix(_1313, float2(2.0) - _1313, step(float2(1.0), _1313));
            }
            else
            {
                _1561 = _550;
            }
            _1560 = _1561;
        }
        float4 _1307 = _57.sample(_57Smplr, _1560);
        float2 _558 = _93 - _549;
        float2 _1562;
        if (_930)
        {
            _1562 = fract(_558);
        }
        else
        {
            float2 _1563;
            if (_119 == 2)
            {
                float2 _1346 = mod(_558, float2(2.0));
                _1563 = mix(_1346, float2(2.0) - _1346, step(float2(1.0), _1346));
            }
            else
            {
                _1563 = _558;
            }
            _1562 = _1563;
        }
        float4 _1340 = _57.sample(_57Smplr, _1562);
        float2 _571 = _432 * 7.0;
        float2 _572 = _93 + _571;
        float2 _1568;
        if (_930)
        {
            _1568 = fract(_572);
        }
        else
        {
            float2 _1569;
            if (_119 == 2)
            {
                float2 _1379 = mod(_572, float2(2.0));
                _1569 = mix(_1379, float2(2.0) - _1379, step(float2(1.0), _1379));
            }
            else
            {
                _1569 = _572;
            }
            _1568 = _1569;
        }
        float4 _1373 = _57.sample(_57Smplr, _1568);
        float2 _580 = _93 - _571;
        float2 _1570;
        if (_930)
        {
            _1570 = fract(_580);
        }
        else
        {
            float2 _1571;
            if (_119 == 2)
            {
                float2 _1412 = mod(_580, float2(2.0));
                _1571 = mix(_1412, float2(2.0) - _1412, step(float2(1.0), _1412));
            }
            else
            {
                _1571 = _580;
            }
            _1570 = _1571;
        }
        float4 _1406 = _57.sample(_57Smplr, _1570);
        float2 _593 = _432 * 8.0;
        float2 _594 = _93 + _593;
        float2 _1576;
        if (_930)
        {
            _1576 = fract(_594);
        }
        else
        {
            float2 _1577;
            if (_119 == 2)
            {
                float2 _1445 = mod(_594, float2(2.0));
                _1577 = mix(_1445, float2(2.0) - _1445, step(float2(1.0), _1445));
            }
            else
            {
                _1577 = _594;
            }
            _1576 = _1577;
        }
        float4 _1439 = _57.sample(_57Smplr, _1576);
        float2 _602 = _93 - _593;
        float2 _1578;
        if (_930)
        {
            _1578 = fract(_602);
        }
        else
        {
            float2 _1579;
            if (_119 == 2)
            {
                float2 _1478 = mod(_602, float2(2.0));
                _1579 = mix(_1478, float2(2.0) - _1478, step(float2(1.0), _1478));
            }
            else
            {
                _1579 = _602;
            }
            _1578 = _1579;
        }
        _1618 = ((((((((_944 * 0.10315261781215667724609375) + ((_977 + _1010) * 0.099978946149349212646484375)) + ((_1043 + _1076) * 0.09103186428546905517578125)) + ((_1109 + _1142) * 0.07786367833614349365234375)) + ((_1175 + _1208) * 0.06256522238254547119140625)) + ((_1241 + _1274) * 0.04722671210765838623046875)) + ((_1307 + _1340) * 0.033488750457763671875)) + ((_1373 + _1406) * 0.02230831794440746307373046875)) + ((_1439 + _57.sample(_57Smplr, _1578)) * 0.013960189186036586761474609375);
    }
    out.m_613 = float4(in.m_614.xyz * _1618.xyz, in.m_614.w * _1618.w);
    return out;
}

