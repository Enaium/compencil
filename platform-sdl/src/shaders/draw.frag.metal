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

// Implementation of signed integer mod accurate to SPIR-V specification
template<typename Tx, typename Ty>
inline Tx spvSMod(Tx x, Ty y)
{
    Tx remainder = x - y * (x / y);
    return select(Tx(remainder + y), remainder, remainder == 0 || (x >= 0) == (y >= 0));
}

constant bool _9521 = {};

struct main0_out
{
    float4 m_860 [[color(0)]];
};

struct main0_in
{
    float2 m_292 [[user(locn0)]];
    int m_463 [[user(locn1)]];
};

fragment main0_out main0(main0_in in [[stage_in]], texture2d<float> _73 [[texture(0)]], texture2d<float> _1059 [[texture(1)]], sampler _73Smplr [[sampler(0)]], sampler _1059Smplr [[sampler(1)]])
{
    main0_out out = {};
    do
    {
        int2 _1147 = int2(_73.get_width(), _73.get_height());
        int _1148 = _1147.x;
        uint4 _1162 = uint4((_73.read(uint2(int2(spvSMod(in.m_463, _1148), in.m_463 / _1148)), 0) * 255.0) + float4(0.5));
        int _770 = int(((_1162.x | (_1162.y << 8u)) | (_1162.z << 16u)) | (_1162.w << 24u));
        bool _772 = _770 == 0;
        bool _781;
        if (_772)
        {
            int _776 = in.m_463 + 1;
            int2 _1188 = int2(_73.get_width(), _73.get_height());
            int _1189 = _1188.x;
            uint4 _1203 = uint4((_73.read(uint2(int2(spvSMod(_776, _1189), _776 / _1189)), 0) * 255.0) + float4(0.5));
            _781 = int(((_1203.x | (_1203.y << 8u)) | (_1203.z << 16u)) | (_1203.w << 24u)) == 0;
        }
        else
        {
            _781 = _772;
        }
        if (_781)
        {
            int _786 = in.m_463 + 2;
            int2 _1229 = int2(_73.get_width(), _73.get_height());
            int _1230 = _1229.x;
            uint4 _1244 = uint4((_73.read(uint2(int2(spvSMod(_786, _1230), _786 / _1230)), 0) * 255.0) + float4(0.5));
            int _789 = int(((_1244.x | (_1244.y << 8u)) | (_1244.z << 16u)) | (_1244.w << 24u));
            int2 _1270 = int2(_73.get_width(), _73.get_height());
            int _1271 = _1270.x;
            uint4 _1285 = uint4((_73.read(uint2(int2(spvSMod(_789, _1271), _789 / _1271)), 0) * 255.0) + float4(0.5));
            if (int(((_1285.x | (_1285.y << 8u)) | (_1285.z << 16u)) | (_1285.w << 24u)) == 0)
            {
                int _800 = in.m_463 + 10;
                int2 _1341 = int2(_73.get_width(), _73.get_height());
                int _1342 = _1341.x;
                uint4 _1356 = uint4((_73.read(uint2(int2(spvSMod(_800, _1342), _800 / _1342)), 0) * 255.0) + float4(0.5));
                int _1307 = in.m_463 + 11;
                int2 _1388 = int2(_73.get_width(), _73.get_height());
                int _1389 = _1388.x;
                uint4 _1403 = uint4((_73.read(uint2(int2(spvSMod(_1307, _1389), _1307 / _1389)), 0) * 255.0) + float4(0.5));
                int _1293 = in.m_463 + 12;
                int2 _1445 = int2(_73.get_width(), _73.get_height());
                int _1446 = _1445.x;
                uint4 _1460 = uint4((_73.read(uint2(int2(spvSMod(_1293, _1446), _1293 / _1446)), 0) * 255.0) + float4(0.5));
                int _1411 = in.m_463 + 13;
                int2 _1492 = int2(_73.get_width(), _73.get_height());
                int _1493 = _1492.x;
                uint4 _1507 = uint4((_73.read(uint2(int2(spvSMod(_1411, _1493), _1411 / _1493)), 0) * 255.0) + float4(0.5));
                float4 _1299 = float4(as_type<float>(((_1356.x | (_1356.y << 8u)) | (_1356.z << 16u)) | (_1356.w << 24u)), as_type<float>(((_1403.x | (_1403.y << 8u)) | (_1403.z << 16u)) | (_1403.w << 24u)), as_type<float>(((_1460.x | (_1460.y << 8u)) | (_1460.z << 16u)) | (_1460.w << 24u)), as_type<float>(((_1507.x | (_1507.y << 8u)) | (_1507.z << 16u)) | (_1507.w << 24u)));
                int _805 = in.m_463 + 4;
                int2 _1570 = int2(_73.get_width(), _73.get_height());
                int _1571 = _1570.x;
                uint4 _1585 = uint4((_73.read(uint2(int2(spvSMod(_805, _1571), _805 / _1571)), 0) * 255.0) + float4(0.5));
                int _1536 = in.m_463 + 5;
                int2 _1617 = int2(_73.get_width(), _73.get_height());
                int _1618 = _1617.x;
                uint4 _1632 = uint4((_73.read(uint2(int2(spvSMod(_1536, _1618), _1536 / _1618)), 0) * 255.0) + float4(0.5));
                int _1519 = in.m_463 + 6;
                int2 _1674 = int2(_73.get_width(), _73.get_height());
                int _1675 = _1674.x;
                uint4 _1689 = uint4((_73.read(uint2(int2(spvSMod(_1519, _1675), _1519 / _1675)), 0) * 255.0) + float4(0.5));
                int _1640 = in.m_463 + 7;
                int2 _1721 = int2(_73.get_width(), _73.get_height());
                int _1722 = _1721.x;
                uint4 _1736 = uint4((_73.read(uint2(int2(spvSMod(_1640, _1722), _1640 / _1722)), 0) * 255.0) + float4(0.5));
                int _1526 = in.m_463 + 8;
                int2 _1778 = int2(_73.get_width(), _73.get_height());
                int _1779 = _1778.x;
                uint4 _1793 = uint4((_73.read(uint2(int2(spvSMod(_1526, _1779), _1526 / _1779)), 0) * 255.0) + float4(0.5));
                int _1744 = in.m_463 + 9;
                int2 _1825 = int2(_73.get_width(), _73.get_height());
                int _1826 = _1825.x;
                uint4 _1840 = uint4((_73.read(uint2(int2(spvSMod(_1744, _1826), _1744 / _1826)), 0) * 255.0) + float4(0.5));
                float2 _1528 = ((float2(as_type<float>(((_1585.x | (_1585.y << 8u)) | (_1585.z << 16u)) | (_1585.w << 24u)), as_type<float>(((_1632.x | (_1632.y << 8u)) | (_1632.z << 16u)) | (_1632.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_1689.x | (_1689.y << 8u)) | (_1689.z << 16u)) | (_1689.w << 24u)), as_type<float>(((_1736.x | (_1736.y << 8u)) | (_1736.z << 16u)) | (_1736.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_1793.x | (_1793.y << 8u)) | (_1793.z << 16u)) | (_1793.w << 24u)), as_type<float>(((_1840.x | (_1840.y << 8u)) | (_1840.z << 16u)) | (_1840.w << 24u)));
                bool _814 = all(_1528 >= _1299.xy);
                bool _822;
                if (_814)
                {
                    _822 = all(_1528 < _1299.zw);
                }
                else
                {
                    _822 = _814;
                }
                if (_822)
                {
                    int _827 = _789 + 1;
                    int2 _1854 = int2(_73.get_width(), _73.get_height());
                    int _1855 = _1854.x;
                    float4 _1848 = float4(uint4((_73.read(uint2(int2(spvSMod(_827, _1855), _827 / _1855)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    float2 _844 = fast::clamp(fast::min(_1528 - _1299.xy, _1299.zw - _1528) + float2(0.5), float2(0.0), float2(1.0));
                    int _846 = in.m_463 + 3;
                    int2 _1901 = int2(_73.get_width(), _73.get_height());
                    int _1902 = _1901.x;
                    uint4 _1916 = uint4((_73.read(uint2(int2(spvSMod(_846, _1902), _846 / _1902)), 0) * 255.0) + float4(0.5));
                    _1848.w = _1848.w * ((as_type<float>(((_1916.x | (_1916.y << 8u)) | (_1916.z << 16u)) | (_1916.w << 24u)) * _844.x) * _844.y);
                    out.m_860 = _1848;
                    break;
                }
                discard_fragment();
            }
        }
        int _866 = in.m_463 + 10;
        if (_770 == 2)
        {
            int _873 = in.m_463 + 4;
            int2 _1979 = int2(_73.get_width(), _73.get_height());
            int _1980 = _1979.x;
            uint4 _1994 = uint4((_73.read(uint2(int2(spvSMod(_873, _1980), _873 / _1980)), 0) * 255.0) + float4(0.5));
            int _1945 = in.m_463 + 5;
            int2 _2026 = int2(_73.get_width(), _73.get_height());
            int _2027 = _2026.x;
            uint4 _2041 = uint4((_73.read(uint2(int2(spvSMod(_1945, _2027), _1945 / _2027)), 0) * 255.0) + float4(0.5));
            int _1928 = in.m_463 + 6;
            int2 _2083 = int2(_73.get_width(), _73.get_height());
            int _2084 = _2083.x;
            uint4 _2098 = uint4((_73.read(uint2(int2(spvSMod(_1928, _2084), _1928 / _2084)), 0) * 255.0) + float4(0.5));
            int _2049 = in.m_463 + 7;
            int2 _2130 = int2(_73.get_width(), _73.get_height());
            int _2131 = _2130.x;
            uint4 _2145 = uint4((_73.read(uint2(int2(spvSMod(_2049, _2131), _2049 / _2131)), 0) * 255.0) + float4(0.5));
            int _1935 = in.m_463 + 8;
            int2 _2187 = int2(_73.get_width(), _73.get_height());
            int _2188 = _2187.x;
            uint4 _2202 = uint4((_73.read(uint2(int2(spvSMod(_1935, _2188), _1935 / _2188)), 0) * 255.0) + float4(0.5));
            int _2153 = in.m_463 + 9;
            int2 _2234 = int2(_73.get_width(), _73.get_height());
            int _2235 = _2234.x;
            uint4 _2249 = uint4((_73.read(uint2(int2(spvSMod(_2153, _2235), _2153 / _2235)), 0) * 255.0) + float4(0.5));
            float2 _1937 = ((float2(as_type<float>(((_1994.x | (_1994.y << 8u)) | (_1994.z << 16u)) | (_1994.w << 24u)), as_type<float>(((_2041.x | (_2041.y << 8u)) | (_2041.z << 16u)) | (_2041.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_2098.x | (_2098.y << 8u)) | (_2098.z << 16u)) | (_2098.w << 24u)), as_type<float>(((_2145.x | (_2145.y << 8u)) | (_2145.z << 16u)) | (_2145.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_2202.x | (_2202.y << 8u)) | (_2202.z << 16u)) | (_2202.w << 24u)), as_type<float>(((_2249.x | (_2249.y << 8u)) | (_2249.z << 16u)) | (_2249.w << 24u)));
            bool _9608;
            do
            {
                int _2267 = in.m_463 + 1;
                int2 _2324 = int2(_73.get_width(), _73.get_height());
                int _2325 = _2324.x;
                uint4 _2339 = uint4((_73.read(uint2(int2(spvSMod(_2267, _2325), _2267 / _2325)), 0) * 255.0) + float4(0.5));
                int _2269 = int(((_2339.x | (_2339.y << 8u)) | (_2339.z << 16u)) | (_2339.w << 24u));
                bool _9601;
                bool _9609;
                int _9591 = _2269;
                for (;;)
                {
                    if (_9591 != 0)
                    {
                        int _2276 = _9591 + 1;
                        int2 _2402 = int2(_73.get_width(), _73.get_height());
                        int _2403 = _2402.x;
                        uint4 _2417 = uint4((_73.read(uint2(int2(spvSMod(_2276, _2403), _2276 / _2403)), 0) * 255.0) + float4(0.5));
                        int _2368 = _9591 + 2;
                        int2 _2449 = int2(_73.get_width(), _73.get_height());
                        int _2450 = _2449.x;
                        uint4 _2464 = uint4((_73.read(uint2(int2(spvSMod(_2368, _2450), _2368 / _2450)), 0) * 255.0) + float4(0.5));
                        int _2351 = _9591 + 3;
                        int2 _2506 = int2(_73.get_width(), _73.get_height());
                        int _2507 = _2506.x;
                        uint4 _2521 = uint4((_73.read(uint2(int2(spvSMod(_2351, _2507), _2351 / _2507)), 0) * 255.0) + float4(0.5));
                        int _2472 = _9591 + 4;
                        int2 _2553 = int2(_73.get_width(), _73.get_height());
                        int _2554 = _2553.x;
                        uint4 _2568 = uint4((_73.read(uint2(int2(spvSMod(_2472, _2554), _2472 / _2554)), 0) * 255.0) + float4(0.5));
                        int _2358 = _9591 + 5;
                        int2 _2610 = int2(_73.get_width(), _73.get_height());
                        int _2611 = _2610.x;
                        uint4 _2625 = uint4((_73.read(uint2(int2(spvSMod(_2358, _2611), _2358 / _2611)), 0) * 255.0) + float4(0.5));
                        int _2576 = _9591 + 6;
                        int2 _2657 = int2(_73.get_width(), _73.get_height());
                        int _2658 = _2657.x;
                        uint4 _2672 = uint4((_73.read(uint2(int2(spvSMod(_2576, _2658), _2576 / _2658)), 0) * 255.0) + float4(0.5));
                        float2 _2360 = ((float2(as_type<float>(((_2417.x | (_2417.y << 8u)) | (_2417.z << 16u)) | (_2417.w << 24u)), as_type<float>(((_2464.x | (_2464.y << 8u)) | (_2464.z << 16u)) | (_2464.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_2521.x | (_2521.y << 8u)) | (_2521.z << 16u)) | (_2521.w << 24u)), as_type<float>(((_2568.x | (_2568.y << 8u)) | (_2568.z << 16u)) | (_2568.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_2625.x | (_2625.y << 8u)) | (_2625.z << 16u)) | (_2625.w << 24u)), as_type<float>(((_2672.x | (_2672.y << 8u)) | (_2672.z << 16u)) | (_2672.w << 24u)));
                        int _2280 = _9591 + 7;
                        int2 _2728 = int2(_73.get_width(), _73.get_height());
                        int _2729 = _2728.x;
                        uint4 _2743 = uint4((_73.read(uint2(int2(spvSMod(_2280, _2729), _2280 / _2729)), 0) * 255.0) + float4(0.5));
                        int _2694 = _9591 + 8;
                        int2 _2775 = int2(_73.get_width(), _73.get_height());
                        int _2776 = _2775.x;
                        uint4 _2790 = uint4((_73.read(uint2(int2(spvSMod(_2694, _2776), _2694 / _2776)), 0) * 255.0) + float4(0.5));
                        int _2680 = _9591 + 9;
                        int2 _2832 = int2(_73.get_width(), _73.get_height());
                        int _2833 = _2832.x;
                        uint4 _2847 = uint4((_73.read(uint2(int2(spvSMod(_2680, _2833), _2680 / _2833)), 0) * 255.0) + float4(0.5));
                        int _2798 = _9591 + 10;
                        int2 _2879 = int2(_73.get_width(), _73.get_height());
                        int _2880 = _2879.x;
                        uint4 _2894 = uint4((_73.read(uint2(int2(spvSMod(_2798, _2880), _2798 / _2880)), 0) * 255.0) + float4(0.5));
                        float4 _2686 = float4(as_type<float>(((_2743.x | (_2743.y << 8u)) | (_2743.z << 16u)) | (_2743.w << 24u)), as_type<float>(((_2790.x | (_2790.y << 8u)) | (_2790.z << 16u)) | (_2790.w << 24u)), as_type<float>(((_2847.x | (_2847.y << 8u)) | (_2847.z << 16u)) | (_2847.w << 24u)), as_type<float>(((_2894.x | (_2894.y << 8u)) | (_2894.z << 16u)) | (_2894.w << 24u)));
                        int _2283 = _9591 + 11;
                        int2 _2950 = int2(_73.get_width(), _73.get_height());
                        int _2951 = _2950.x;
                        uint4 _2965 = uint4((_73.read(uint2(int2(spvSMod(_2283, _2951), _2283 / _2951)), 0) * 255.0) + float4(0.5));
                        int _2916 = _9591 + 12;
                        int2 _2997 = int2(_73.get_width(), _73.get_height());
                        int _2998 = _2997.x;
                        uint4 _3012 = uint4((_73.read(uint2(int2(spvSMod(_2916, _2998), _2916 / _2998)), 0) * 255.0) + float4(0.5));
                        int _2902 = _9591 + 13;
                        int2 _3054 = int2(_73.get_width(), _73.get_height());
                        int _3055 = _3054.x;
                        uint4 _3069 = uint4((_73.read(uint2(int2(spvSMod(_2902, _3055), _2902 / _3055)), 0) * 255.0) + float4(0.5));
                        int _3020 = _9591 + 14;
                        int2 _3101 = int2(_73.get_width(), _73.get_height());
                        int _3102 = _3101.x;
                        uint4 _3116 = uint4((_73.read(uint2(int2(spvSMod(_3020, _3102), _3020 / _3102)), 0) * 255.0) + float4(0.5));
                        bool _9595;
                        do
                        {
                            bool _3133 = any(_2360 < _2686.xy);
                            bool _3142;
                            if (!_3133)
                            {
                                _3142 = any(_2360 >= _2686.zw);
                            }
                            else
                            {
                                _3142 = _3133;
                            }
                            if (_3142)
                            {
                                _9595 = false;
                                break;
                            }
                            float2 _3150 = (_2686.zw - _2686.xy) * 0.5;
                            float2 _3156 = _2360 - (_2686.xy + _3150);
                            float _9594;
                            if (_3156.y < 0.0)
                            {
                                _9594 = (_3156.x < 0.0) ? as_type<float>(((_2965.x | (_2965.y << 8u)) | (_2965.z << 16u)) | (_2965.w << 24u)) : as_type<float>(((_3012.x | (_3012.y << 8u)) | (_3012.z << 16u)) | (_3012.w << 24u));
                            }
                            else
                            {
                                _9594 = (_3156.x < 0.0) ? as_type<float>(((_3116.x | (_3116.y << 8u)) | (_3116.z << 16u)) | (_3116.w << 24u)) : as_type<float>(((_3069.x | (_3069.y << 8u)) | (_3069.z << 16u)) | (_3069.w << 24u));
                            }
                            float2 _3194 = fast::max((abs(_3156) - _3150) + float2(_9594), float2(0.0));
                            _9595 = dot(_3194, _3194) <= (_9594 * _9594);
                            break;
                        } while(false);
                        if (!_9595)
                        {
                            _9609 = false;
                            _9601 = true;
                            break;
                        }
                        int2 _3229 = int2(_73.get_width(), _73.get_height());
                        int _3230 = _3229.x;
                        uint4 _3244 = uint4((_73.read(uint2(int2(spvSMod(_9591, _3230), _9591 / _3230)), 0) * 255.0) + float4(0.5));
                        _9591 = int(((_3244.x | (_3244.y << 8u)) | (_3244.z << 16u)) | (_3244.w << 24u));
                        continue;
                    }
                    else
                    {
                        _9609 = _9521;
                        _9601 = false;
                        break;
                    }
                }
                if (_9601)
                {
                    _9608 = _9609;
                    break;
                }
                _9608 = true;
                break;
            } while(false);
            if (_9608)
            {
                int2 _3300 = int2(_73.get_width(), _73.get_height());
                int _3301 = _3300.x;
                uint4 _3315 = uint4((_73.read(uint2(int2(spvSMod(_866, _3301), _866 / _3301)), 0) * 255.0) + float4(0.5));
                int _3266 = in.m_463 + 11;
                int2 _3347 = int2(_73.get_width(), _73.get_height());
                int _3348 = _3347.x;
                uint4 _3362 = uint4((_73.read(uint2(int2(spvSMod(_3266, _3348), _3266 / _3348)), 0) * 255.0) + float4(0.5));
                int _3252 = in.m_463 + 12;
                int2 _3404 = int2(_73.get_width(), _73.get_height());
                int _3405 = _3404.x;
                uint4 _3419 = uint4((_73.read(uint2(int2(spvSMod(_3252, _3405), _3252 / _3405)), 0) * 255.0) + float4(0.5));
                int _3370 = in.m_463 + 13;
                int2 _3451 = int2(_73.get_width(), _73.get_height());
                int _3452 = _3451.x;
                uint4 _3466 = uint4((_73.read(uint2(int2(spvSMod(_3370, _3452), _3370 / _3452)), 0) * 255.0) + float4(0.5));
                float4 _3258 = float4(as_type<float>(((_3315.x | (_3315.y << 8u)) | (_3315.z << 16u)) | (_3315.w << 24u)), as_type<float>(((_3362.x | (_3362.y << 8u)) | (_3362.z << 16u)) | (_3362.w << 24u)), as_type<float>(((_3419.x | (_3419.y << 8u)) | (_3419.z << 16u)) | (_3419.w << 24u)), as_type<float>(((_3466.x | (_3466.y << 8u)) | (_3466.z << 16u)) | (_3466.w << 24u)));
                int _889 = in.m_463 + 14;
                int2 _3522 = int2(_73.get_width(), _73.get_height());
                int _3523 = _3522.x;
                uint4 _3537 = uint4((_73.read(uint2(int2(spvSMod(_889, _3523), _889 / _3523)), 0) * 255.0) + float4(0.5));
                float _3496 = as_type<float>(((_3537.x | (_3537.y << 8u)) | (_3537.z << 16u)) | (_3537.w << 24u));
                int _3488 = in.m_463 + 15;
                int2 _3569 = int2(_73.get_width(), _73.get_height());
                int _3570 = _3569.x;
                uint4 _3584 = uint4((_73.read(uint2(int2(spvSMod(_3488, _3570), _3488 / _3570)), 0) * 255.0) + float4(0.5));
                float _3543 = as_type<float>(((_3584.x | (_3584.y << 8u)) | (_3584.z << 16u)) | (_3584.w << 24u));
                int _3474 = in.m_463 + 16;
                int2 _3626 = int2(_73.get_width(), _73.get_height());
                int _3627 = _3626.x;
                uint4 _3641 = uint4((_73.read(uint2(int2(spvSMod(_3474, _3627), _3474 / _3627)), 0) * 255.0) + float4(0.5));
                float _3600 = as_type<float>(((_3641.x | (_3641.y << 8u)) | (_3641.z << 16u)) | (_3641.w << 24u));
                int _3592 = in.m_463 + 17;
                int2 _3673 = int2(_73.get_width(), _73.get_height());
                int _3674 = _3673.x;
                uint4 _3688 = uint4((_73.read(uint2(int2(spvSMod(_3592, _3674), _3592 / _3674)), 0) * 255.0) + float4(0.5));
                float _3647 = as_type<float>(((_3688.x | (_3688.y << 8u)) | (_3688.z << 16u)) | (_3688.w << 24u));
                int _894 = in.m_463 + 18;
                int2 _3720 = int2(_73.get_width(), _73.get_height());
                int _3721 = _3720.x;
                uint4 _3735 = uint4((_73.read(uint2(int2(spvSMod(_894, _3721), _894 / _3721)), 0) * 255.0) + float4(0.5));
                float _3694 = as_type<float>(((_3735.x | (_3735.y << 8u)) | (_3735.z << 16u)) | (_3735.w << 24u));
                if (_3694 > 0.0)
                {
                    float2 _3750 = (_3258.zw - _3258.xy) * 0.5;
                    float2 _3756 = _1937 - (_3258.xy + _3750);
                    float _9620;
                    if (_3756.y < 0.0)
                    {
                        _9620 = (_3756.x < 0.0) ? _3496 : _3543;
                    }
                    else
                    {
                        _9620 = (_3756.x < 0.0) ? _3647 : _3600;
                    }
                    float2 _3794 = fast::max((abs(_3756) - _3750) + float2(_9620), float2(0.0));
                    float _3805 = (length(_3794) + fast::min(fast::max(_3794.x, _3794.y), 0.0)) - _9620;
                    float _913 = -_3694;
                    float4 _917 = _3258 + float4(_3694, _3694, _913, _913);
                    float4 _923 = fast::max(float4(_3496, _3543, _3600, _3647) - float4(_3694), float4(0.0));
                    float2 _3818 = _917.xy;
                    float2 _3820 = (_917.zw - _3818) * 0.5;
                    float2 _3826 = _1937 - (_3818 + _3820);
                    float _9623;
                    if (_3826.y < 0.0)
                    {
                        float _9622;
                        if (_3826.x < 0.0)
                        {
                            _9622 = _923.x;
                        }
                        else
                        {
                            _9622 = _923.y;
                        }
                        _9623 = _9622;
                    }
                    else
                    {
                        float _9621;
                        if (_3826.x < 0.0)
                        {
                            _9621 = _923.w;
                        }
                        else
                        {
                            _9621 = _923.z;
                        }
                        _9623 = _9621;
                    }
                    float2 _3864 = fast::max((abs(_3826) - _3820) + float2(_9623), float2(0.0));
                    float _931 = fwidth(_3805);
                    float _933 = fast::max(_931, 9.9999997473787516355514526367188e-05);
                    float _946 = fast::clamp(0.5 - (_3805 / _933), 0.0, 1.0) * (1.0 - fast::clamp(0.5 - (((length(_3864) + fast::min(fast::max(_3864.x, _3864.y), 0.0)) - _9623) / _933), 0.0, 1.0));
                    if (_946 > 0.0)
                    {
                        int _953 = in.m_463 + 2;
                        int2 _3901 = int2(_73.get_width(), _73.get_height());
                        int _3902 = _3901.x;
                        uint4 _3916 = uint4((_73.read(uint2(int2(spvSMod(_953, _3902), _953 / _3902)), 0) * 255.0) + float4(0.5));
                        int _956 = int(((_3916.x | (_3916.y << 8u)) | (_3916.z << 16u)) | (_3916.w << 24u));
                        float4 _9635;
                        do
                        {
                            int2 _4118 = int2(_73.get_width(), _73.get_height());
                            int _4119 = _4118.x;
                            uint4 _4133 = uint4((_73.read(uint2(int2(spvSMod(_956, _4119), _956 / _4119)), 0) * 255.0) + float4(0.5));
                            int _3948 = int(((_4133.x | (_4133.y << 8u)) | (_4133.z << 16u)) | (_4133.w << 24u));
                            if (_3948 == 0)
                            {
                                int _3953 = _956 + 1;
                                int2 _4147 = int2(_73.get_width(), _73.get_height());
                                int _4148 = _4147.x;
                                _9635 = float4(uint4((_73.read(uint2(int2(spvSMod(_3953, _4148), _3953 / _4148)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                                break;
                            }
                            int _3958 = _956 + 1;
                            int2 _4204 = int2(_73.get_width(), _73.get_height());
                            int _4205 = _4204.x;
                            uint4 _4219 = uint4((_73.read(uint2(int2(spvSMod(_3958, _4205), _3958 / _4205)), 0) * 255.0) + float4(0.5));
                            int _4170 = _956 + 2;
                            int2 _4251 = int2(_73.get_width(), _73.get_height());
                            int _4252 = _4251.x;
                            uint4 _4266 = uint4((_73.read(uint2(int2(spvSMod(_4170, _4252), _4170 / _4252)), 0) * 255.0) + float4(0.5));
                            float2 _3960 = in.m_292 - float2(as_type<float>(((_4219.x | (_4219.y << 8u)) | (_4219.z << 16u)) | (_4219.w << 24u)), as_type<float>(((_4266.x | (_4266.y << 8u)) | (_4266.z << 16u)) | (_4266.w << 24u)));
                            int _3962 = _956 + 3;
                            int2 _4308 = int2(_73.get_width(), _73.get_height());
                            int _4309 = _4308.x;
                            uint4 _4323 = uint4((_73.read(uint2(int2(spvSMod(_3962, _4309), _3962 / _4309)), 0) * 255.0) + float4(0.5));
                            float _4282 = as_type<float>(((_4323.x | (_4323.y << 8u)) | (_4323.z << 16u)) | (_4323.w << 24u));
                            int _4274 = _956 + 4;
                            int2 _4355 = int2(_73.get_width(), _73.get_height());
                            int _4356 = _4355.x;
                            uint4 _4370 = uint4((_73.read(uint2(int2(spvSMod(_4274, _4356), _4274 / _4356)), 0) * 255.0) + float4(0.5));
                            float _9624;
                            if (_3948 == 1)
                            {
                                _9624 = dot(_3960, float2(_4282, as_type<float>(((_4370.x | (_4370.y << 8u)) | (_4370.z << 16u)) | (_4370.w << 24u))));
                            }
                            else
                            {
                                float _9625;
                                if (_3948 == 2)
                                {
                                    _9625 = length(_3960) * _4282;
                                }
                                else
                                {
                                    _9625 = fract(((precise::atan2(_3960.y, _3960.x) * 0.15915493667125701904296875) + 0.5) - _4282);
                                }
                                _9624 = _9625;
                            }
                            int _3994 = _956 + 5;
                            int2 _4396 = int2(_73.get_width(), _73.get_height());
                            int _4397 = _4396.x;
                            uint4 _4411 = uint4((_73.read(uint2(int2(spvSMod(_3994, _4397), _3994 / _4397)), 0) * 255.0) + float4(0.5));
                            int _3996 = int(((_4411.x | (_4411.y << 8u)) | (_4411.z << 16u)) | (_4411.w << 24u));
                            float _9626;
                            if (_3996 == 1)
                            {
                                _9626 = fract(_9624);
                            }
                            else
                            {
                                _9626 = _9624;
                            }
                            float _9627;
                            if (_3996 == 2)
                            {
                                _9627 = 1.0 - abs(mod(_9626, 2.0) - 1.0);
                            }
                            else
                            {
                                _9627 = _9626;
                            }
                            int _4013 = _956 + 6;
                            int2 _4437 = int2(_73.get_width(), _73.get_height());
                            int _4438 = _4437.x;
                            uint4 _4452 = uint4((_73.read(uint2(int2(spvSMod(_4013, _4438), _4013 / _4438)), 0) * 255.0) + float4(0.5));
                            int _4015 = int(((_4452.x | (_4452.y << 8u)) | (_4452.z << 16u)) | (_4452.w << 24u));
                            int _4017 = _956 + 7;
                            if (_4015 == 0)
                            {
                                _9635 = float4(0.0);
                                break;
                            }
                            if ((_4015 == 1) || (_9627 <= 0.0))
                            {
                                int _4029 = _956 + 8;
                                int2 _4466 = int2(_73.get_width(), _73.get_height());
                                int _4467 = _4466.x;
                                _9635 = float4(uint4((_73.read(uint2(int2(spvSMod(_4029, _4467), _4029 / _4467)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                                break;
                            }
                            if (_9627 >= 1.0)
                            {
                                int _4039 = (_4017 + (2 * _4015)) - 1;
                                int2 _4495 = int2(_73.get_width(), _73.get_height());
                                int _4496 = _4495.x;
                                _9635 = float4(uint4((_73.read(uint2(int2(spvSMod(_4039, _4496), _4039 / _4496)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                                break;
                            }
                            int _9630;
                            _9630 = _4017;
                            int _9628 = 1;
                            for (;;)
                            {
                                bool _4047 = _9628 < (_4015 - 1);
                                bool _4055;
                                if (_4047)
                                {
                                    int _4051 = _9630 + 2;
                                    int2 _4542 = int2(_73.get_width(), _73.get_height());
                                    int _4543 = _4542.x;
                                    uint4 _4557 = uint4((_73.read(uint2(int2(spvSMod(_4051, _4543), _4051 / _4543)), 0) * 255.0) + float4(0.5));
                                    _4055 = _9627 > as_type<float>(((_4557.x | (_4557.y << 8u)) | (_4557.z << 16u)) | (_4557.w << 24u));
                                }
                                else
                                {
                                    _4055 = _4047;
                                }
                                if (_4055)
                                {
                                    _9630 += 2;
                                    _9628++;
                                    continue;
                                }
                                else
                                {
                                    break;
                                }
                            }
                            int2 _4589 = int2(_73.get_width(), _73.get_height());
                            int _4590 = _4589.x;
                            uint4 _4604 = uint4((_73.read(uint2(int2(spvSMod(_9630, _4590), _9630 / _4590)), 0) * 255.0) + float4(0.5));
                            float _4563 = as_type<float>(((_4604.x | (_4604.y << 8u)) | (_4604.z << 16u)) | (_4604.w << 24u));
                            int _4066 = _9630 + 2;
                            int2 _4636 = int2(_73.get_width(), _73.get_height());
                            int _4637 = _4636.x;
                            uint4 _4651 = uint4((_73.read(uint2(int2(spvSMod(_4066, _4637), _4066 / _4637)), 0) * 255.0) + float4(0.5));
                            float _4610 = as_type<float>(((_4651.x | (_4651.y << 8u)) | (_4651.z << 16u)) | (_4651.w << 24u));
                            int _4069 = _9630 + 1;
                            int2 _4665 = int2(_73.get_width(), _73.get_height());
                            int _4666 = _4665.x;
                            int _4072 = _9630 + 3;
                            int2 _4694 = int2(_73.get_width(), _73.get_height());
                            int _4695 = _4694.x;
                            float _9633;
                            if (_4610 > _4563)
                            {
                                _9633 = fast::clamp((_9627 - _4563) / (_4610 - _4563), 0.0, 1.0);
                            }
                            else
                            {
                                _9633 = 0.0;
                            }
                            _9635 = mix(float4(uint4((_73.read(uint2(int2(spvSMod(_4069, _4666), _4069 / _4666)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_73.read(uint2(int2(spvSMod(_4072, _4695), _4072 / _4695)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_9633));
                            break;
                        } while(false);
                        int _965 = in.m_463 + 3;
                        int2 _4741 = int2(_73.get_width(), _73.get_height());
                        int _4742 = _4741.x;
                        uint4 _4756 = uint4((_73.read(uint2(int2(spvSMod(_965, _4742), _965 / _4742)), 0) * 255.0) + float4(0.5));
                        out.m_860 = float4(_9635.xyz, (_9635.w * as_type<float>(((_4756.x | (_4756.y << 8u)) | (_4756.z << 16u)) | (_4756.w << 24u))) * _946);
                        break;
                    }
                }
            }
            discard_fragment();
        }
        float _9473;
        _9473 = 0.0;
        bool _9515;
        float _9636;
        bool _9518;
        for (int _9472 = 0; _9472 < 4; _9518 = _9515, _9473 = _9636, _9472++)
        {
            float2 _1000 = in.m_292 + ((float2(float(_9472 & 1), float(_9472 >> 1)) * 0.5) - float2(0.25));
            bool _9541;
            do
            {
                do
                {
                    int _4959 = in.m_463 + 1;
                    int2 _5016 = int2(_73.get_width(), _73.get_height());
                    int _5017 = _5016.x;
                    uint4 _5031 = uint4((_73.read(uint2(int2(spvSMod(_4959, _5017), _4959 / _5017)), 0) * 255.0) + float4(0.5));
                    int _4961 = int(((_5031.x | (_5031.y << 8u)) | (_5031.z << 16u)) | (_5031.w << 24u));
                    bool _9508;
                    bool _9516;
                    int _9498 = _4961;
                    for (;;)
                    {
                        if (_9498 != 0)
                        {
                            int _4968 = _9498 + 1;
                            int2 _5094 = int2(_73.get_width(), _73.get_height());
                            int _5095 = _5094.x;
                            uint4 _5109 = uint4((_73.read(uint2(int2(spvSMod(_4968, _5095), _4968 / _5095)), 0) * 255.0) + float4(0.5));
                            int _5060 = _9498 + 2;
                            int2 _5141 = int2(_73.get_width(), _73.get_height());
                            int _5142 = _5141.x;
                            uint4 _5156 = uint4((_73.read(uint2(int2(spvSMod(_5060, _5142), _5060 / _5142)), 0) * 255.0) + float4(0.5));
                            int _5043 = _9498 + 3;
                            int2 _5198 = int2(_73.get_width(), _73.get_height());
                            int _5199 = _5198.x;
                            uint4 _5213 = uint4((_73.read(uint2(int2(spvSMod(_5043, _5199), _5043 / _5199)), 0) * 255.0) + float4(0.5));
                            int _5164 = _9498 + 4;
                            int2 _5245 = int2(_73.get_width(), _73.get_height());
                            int _5246 = _5245.x;
                            uint4 _5260 = uint4((_73.read(uint2(int2(spvSMod(_5164, _5246), _5164 / _5246)), 0) * 255.0) + float4(0.5));
                            int _5050 = _9498 + 5;
                            int2 _5302 = int2(_73.get_width(), _73.get_height());
                            int _5303 = _5302.x;
                            uint4 _5317 = uint4((_73.read(uint2(int2(spvSMod(_5050, _5303), _5050 / _5303)), 0) * 255.0) + float4(0.5));
                            int _5268 = _9498 + 6;
                            int2 _5349 = int2(_73.get_width(), _73.get_height());
                            int _5350 = _5349.x;
                            uint4 _5364 = uint4((_73.read(uint2(int2(spvSMod(_5268, _5350), _5268 / _5350)), 0) * 255.0) + float4(0.5));
                            float2 _5052 = ((float2(as_type<float>(((_5109.x | (_5109.y << 8u)) | (_5109.z << 16u)) | (_5109.w << 24u)), as_type<float>(((_5156.x | (_5156.y << 8u)) | (_5156.z << 16u)) | (_5156.w << 24u))) * _1000.x) + (float2(as_type<float>(((_5213.x | (_5213.y << 8u)) | (_5213.z << 16u)) | (_5213.w << 24u)), as_type<float>(((_5260.x | (_5260.y << 8u)) | (_5260.z << 16u)) | (_5260.w << 24u))) * _1000.y)) + float2(as_type<float>(((_5317.x | (_5317.y << 8u)) | (_5317.z << 16u)) | (_5317.w << 24u)), as_type<float>(((_5364.x | (_5364.y << 8u)) | (_5364.z << 16u)) | (_5364.w << 24u)));
                            int _4972 = _9498 + 7;
                            int2 _5420 = int2(_73.get_width(), _73.get_height());
                            int _5421 = _5420.x;
                            uint4 _5435 = uint4((_73.read(uint2(int2(spvSMod(_4972, _5421), _4972 / _5421)), 0) * 255.0) + float4(0.5));
                            int _5386 = _9498 + 8;
                            int2 _5467 = int2(_73.get_width(), _73.get_height());
                            int _5468 = _5467.x;
                            uint4 _5482 = uint4((_73.read(uint2(int2(spvSMod(_5386, _5468), _5386 / _5468)), 0) * 255.0) + float4(0.5));
                            int _5372 = _9498 + 9;
                            int2 _5524 = int2(_73.get_width(), _73.get_height());
                            int _5525 = _5524.x;
                            uint4 _5539 = uint4((_73.read(uint2(int2(spvSMod(_5372, _5525), _5372 / _5525)), 0) * 255.0) + float4(0.5));
                            int _5490 = _9498 + 10;
                            int2 _5571 = int2(_73.get_width(), _73.get_height());
                            int _5572 = _5571.x;
                            uint4 _5586 = uint4((_73.read(uint2(int2(spvSMod(_5490, _5572), _5490 / _5572)), 0) * 255.0) + float4(0.5));
                            float4 _5378 = float4(as_type<float>(((_5435.x | (_5435.y << 8u)) | (_5435.z << 16u)) | (_5435.w << 24u)), as_type<float>(((_5482.x | (_5482.y << 8u)) | (_5482.z << 16u)) | (_5482.w << 24u)), as_type<float>(((_5539.x | (_5539.y << 8u)) | (_5539.z << 16u)) | (_5539.w << 24u)), as_type<float>(((_5586.x | (_5586.y << 8u)) | (_5586.z << 16u)) | (_5586.w << 24u)));
                            int _4975 = _9498 + 11;
                            int2 _5642 = int2(_73.get_width(), _73.get_height());
                            int _5643 = _5642.x;
                            uint4 _5657 = uint4((_73.read(uint2(int2(spvSMod(_4975, _5643), _4975 / _5643)), 0) * 255.0) + float4(0.5));
                            int _5608 = _9498 + 12;
                            int2 _5689 = int2(_73.get_width(), _73.get_height());
                            int _5690 = _5689.x;
                            uint4 _5704 = uint4((_73.read(uint2(int2(spvSMod(_5608, _5690), _5608 / _5690)), 0) * 255.0) + float4(0.5));
                            int _5594 = _9498 + 13;
                            int2 _5746 = int2(_73.get_width(), _73.get_height());
                            int _5747 = _5746.x;
                            uint4 _5761 = uint4((_73.read(uint2(int2(spvSMod(_5594, _5747), _5594 / _5747)), 0) * 255.0) + float4(0.5));
                            int _5712 = _9498 + 14;
                            int2 _5793 = int2(_73.get_width(), _73.get_height());
                            int _5794 = _5793.x;
                            uint4 _5808 = uint4((_73.read(uint2(int2(spvSMod(_5712, _5794), _5712 / _5794)), 0) * 255.0) + float4(0.5));
                            bool _9502;
                            do
                            {
                                bool _5825 = any(_5052 < _5378.xy);
                                bool _5834;
                                if (!_5825)
                                {
                                    _5834 = any(_5052 >= _5378.zw);
                                }
                                else
                                {
                                    _5834 = _5825;
                                }
                                if (_5834)
                                {
                                    _9502 = false;
                                    break;
                                }
                                float2 _5842 = (_5378.zw - _5378.xy) * 0.5;
                                float2 _5848 = _5052 - (_5378.xy + _5842);
                                float _9501;
                                if (_5848.y < 0.0)
                                {
                                    _9501 = (_5848.x < 0.0) ? as_type<float>(((_5657.x | (_5657.y << 8u)) | (_5657.z << 16u)) | (_5657.w << 24u)) : as_type<float>(((_5704.x | (_5704.y << 8u)) | (_5704.z << 16u)) | (_5704.w << 24u));
                                }
                                else
                                {
                                    _9501 = (_5848.x < 0.0) ? as_type<float>(((_5808.x | (_5808.y << 8u)) | (_5808.z << 16u)) | (_5808.w << 24u)) : as_type<float>(((_5761.x | (_5761.y << 8u)) | (_5761.z << 16u)) | (_5761.w << 24u));
                                }
                                float2 _5886 = fast::max((abs(_5848) - _5842) + float2(_9501), float2(0.0));
                                _9502 = dot(_5886, _5886) <= (_9501 * _9501);
                                break;
                            } while(false);
                            if (!_9502)
                            {
                                _9516 = false;
                                _9508 = true;
                                break;
                            }
                            int2 _5921 = int2(_73.get_width(), _73.get_height());
                            int _5922 = _5921.x;
                            uint4 _5936 = uint4((_73.read(uint2(int2(spvSMod(_9498, _5922), _9498 / _5922)), 0) * 255.0) + float4(0.5));
                            _9498 = int(((_5936.x | (_5936.y << 8u)) | (_5936.z << 16u)) | (_5936.w << 24u));
                            continue;
                        }
                        else
                        {
                            _9516 = _9518;
                            _9508 = false;
                            break;
                        }
                    }
                    if (_9508)
                    {
                        _9515 = _9516;
                        break;
                    }
                    _9515 = true;
                    break;
                } while(false);
                if (!_9515)
                {
                    _9541 = false;
                    break;
                }
                int _4792 = in.m_463 + 4;
                int2 _5999 = int2(_73.get_width(), _73.get_height());
                int _6000 = _5999.x;
                uint4 _6014 = uint4((_73.read(uint2(int2(spvSMod(_4792, _6000), _4792 / _6000)), 0) * 255.0) + float4(0.5));
                int _5965 = in.m_463 + 5;
                int2 _6046 = int2(_73.get_width(), _73.get_height());
                int _6047 = _6046.x;
                uint4 _6061 = uint4((_73.read(uint2(int2(spvSMod(_5965, _6047), _5965 / _6047)), 0) * 255.0) + float4(0.5));
                int _5948 = in.m_463 + 6;
                int2 _6103 = int2(_73.get_width(), _73.get_height());
                int _6104 = _6103.x;
                uint4 _6118 = uint4((_73.read(uint2(int2(spvSMod(_5948, _6104), _5948 / _6104)), 0) * 255.0) + float4(0.5));
                int _6069 = in.m_463 + 7;
                int2 _6150 = int2(_73.get_width(), _73.get_height());
                int _6151 = _6150.x;
                uint4 _6165 = uint4((_73.read(uint2(int2(spvSMod(_6069, _6151), _6069 / _6151)), 0) * 255.0) + float4(0.5));
                int _5955 = in.m_463 + 8;
                int2 _6207 = int2(_73.get_width(), _73.get_height());
                int _6208 = _6207.x;
                uint4 _6222 = uint4((_73.read(uint2(int2(spvSMod(_5955, _6208), _5955 / _6208)), 0) * 255.0) + float4(0.5));
                int _6173 = in.m_463 + 9;
                int2 _6254 = int2(_73.get_width(), _73.get_height());
                int _6255 = _6254.x;
                uint4 _6269 = uint4((_73.read(uint2(int2(spvSMod(_6173, _6255), _6173 / _6255)), 0) * 255.0) + float4(0.5));
                float2 _5957 = ((float2(as_type<float>(((_6014.x | (_6014.y << 8u)) | (_6014.z << 16u)) | (_6014.w << 24u)), as_type<float>(((_6061.x | (_6061.y << 8u)) | (_6061.z << 16u)) | (_6061.w << 24u))) * _1000.x) + (float2(as_type<float>(((_6118.x | (_6118.y << 8u)) | (_6118.z << 16u)) | (_6118.w << 24u)), as_type<float>(((_6165.x | (_6165.y << 8u)) | (_6165.z << 16u)) | (_6165.w << 24u))) * _1000.y)) + float2(as_type<float>(((_6222.x | (_6222.y << 8u)) | (_6222.z << 16u)) | (_6222.w << 24u)), as_type<float>(((_6269.x | (_6269.y << 8u)) | (_6269.z << 16u)) | (_6269.w << 24u)));
                int2 _6325 = int2(_73.get_width(), _73.get_height());
                int _6326 = _6325.x;
                uint4 _6340 = uint4((_73.read(uint2(int2(spvSMod(_866, _6326), _866 / _6326)), 0) * 255.0) + float4(0.5));
                int _6291 = in.m_463 + 11;
                int2 _6372 = int2(_73.get_width(), _73.get_height());
                int _6373 = _6372.x;
                uint4 _6387 = uint4((_73.read(uint2(int2(spvSMod(_6291, _6373), _6291 / _6373)), 0) * 255.0) + float4(0.5));
                int _6277 = in.m_463 + 12;
                int2 _6429 = int2(_73.get_width(), _73.get_height());
                int _6430 = _6429.x;
                uint4 _6444 = uint4((_73.read(uint2(int2(spvSMod(_6277, _6430), _6277 / _6430)), 0) * 255.0) + float4(0.5));
                int _6395 = in.m_463 + 13;
                int2 _6476 = int2(_73.get_width(), _73.get_height());
                int _6477 = _6476.x;
                uint4 _6491 = uint4((_73.read(uint2(int2(spvSMod(_6395, _6477), _6395 / _6477)), 0) * 255.0) + float4(0.5));
                float4 _6283 = float4(as_type<float>(((_6340.x | (_6340.y << 8u)) | (_6340.z << 16u)) | (_6340.w << 24u)), as_type<float>(((_6387.x | (_6387.y << 8u)) | (_6387.z << 16u)) | (_6387.w << 24u)), as_type<float>(((_6444.x | (_6444.y << 8u)) | (_6444.z << 16u)) | (_6444.w << 24u)), as_type<float>(((_6491.x | (_6491.y << 8u)) | (_6491.z << 16u)) | (_6491.w << 24u)));
                if (_770 == 3)
                {
                    int _4801 = in.m_463 + 16;
                    int _4803 = in.m_463 + 14;
                    int2 _6517 = int2(_73.get_width(), _73.get_height());
                    int _6518 = _6517.x;
                    uint4 _6532 = uint4((_73.read(uint2(int2(spvSMod(_4803, _6518), _4803 / _6518)), 0) * 255.0) + float4(0.5));
                    int _4807 = _4801 + (int(((_6532.x | (_6532.y << 8u)) | (_6532.z << 16u)) | (_6532.w << 24u)) * 4);
                    int _9536;
                    _9536 = 0;
                    int _9654;
                    for (int _9535 = _4801; _9535 < _4807; _9536 = _9654, _9535 += 4)
                    {
                        int2 _6588 = int2(_73.get_width(), _73.get_height());
                        int _6589 = _6588.x;
                        uint4 _6603 = uint4((_73.read(uint2(int2(spvSMod(_9535, _6589), _9535 / _6589)), 0) * 255.0) + float4(0.5));
                        float _6562 = as_type<float>(((_6603.x | (_6603.y << 8u)) | (_6603.z << 16u)) | (_6603.w << 24u));
                        int _6554 = _9535 + 1;
                        int2 _6635 = int2(_73.get_width(), _73.get_height());
                        int _6636 = _6635.x;
                        uint4 _6650 = uint4((_73.read(uint2(int2(spvSMod(_6554, _6636), _6554 / _6636)), 0) * 255.0) + float4(0.5));
                        float _6609 = as_type<float>(((_6650.x | (_6650.y << 8u)) | (_6650.z << 16u)) | (_6650.w << 24u));
                        int _6540 = _9535 + 2;
                        int2 _6692 = int2(_73.get_width(), _73.get_height());
                        int _6693 = _6692.x;
                        uint4 _6707 = uint4((_73.read(uint2(int2(spvSMod(_6540, _6693), _6540 / _6693)), 0) * 255.0) + float4(0.5));
                        int _6658 = _9535 + 3;
                        int2 _6739 = int2(_73.get_width(), _73.get_height());
                        int _6740 = _6739.x;
                        uint4 _6754 = uint4((_73.read(uint2(int2(spvSMod(_6658, _6740), _6658 / _6740)), 0) * 255.0) + float4(0.5));
                        float _6713 = as_type<float>(((_6754.x | (_6754.y << 8u)) | (_6754.z << 16u)) | (_6754.w << 24u));
                        bool _4828 = (_6609 <= _5957.y) != (_6713 <= _5957.y);
                        bool _4854;
                        if (_4828)
                        {
                            _4854 = (_6562 + (((_5957.y - _6609) * (as_type<float>(((_6707.x | (_6707.y << 8u)) | (_6707.z << 16u)) | (_6707.w << 24u)) - _6562)) / (_6713 - _6609))) > _5957.x;
                        }
                        else
                        {
                            _4854 = _4828;
                        }
                        if (_4854)
                        {
                            _9654 = _9536 + ((_6713 > _6609) ? 1 : (-1));
                        }
                        else
                        {
                            _9654 = _9536;
                        }
                    }
                    int _4870 = in.m_463 + 15;
                    int2 _6780 = int2(_73.get_width(), _73.get_height());
                    int _6781 = _6780.x;
                    uint4 _6795 = uint4((_73.read(uint2(int2(spvSMod(_4870, _6781), _4870 / _6781)), 0) * 255.0) + float4(0.5));
                    bool _9537;
                    if ((((_6795.x | (_6795.y << 8u)) | (_6795.z << 16u)) | (_6795.w << 24u)) == 0u)
                    {
                        _9537 = _9536 != 0;
                    }
                    else
                    {
                        _9537 = (_9536 & 1) != 0;
                    }
                    _9541 = _9537;
                    break;
                }
                if (((_770 == 4) || (_770 == 5)) || _772)
                {
                    bool _4896 = all(_5957 >= _6283.xy);
                    bool _4904;
                    if (_4896)
                    {
                        _4904 = all(_5957 < _6283.zw);
                    }
                    else
                    {
                        _4904 = _4896;
                    }
                    _9541 = _4904;
                    break;
                }
                int _4907 = in.m_463 + 14;
                int2 _6851 = int2(_73.get_width(), _73.get_height());
                int _6852 = _6851.x;
                uint4 _6866 = uint4((_73.read(uint2(int2(spvSMod(_4907, _6852), _4907 / _6852)), 0) * 255.0) + float4(0.5));
                float _6825 = as_type<float>(((_6866.x | (_6866.y << 8u)) | (_6866.z << 16u)) | (_6866.w << 24u));
                int _6817 = in.m_463 + 15;
                int2 _6898 = int2(_73.get_width(), _73.get_height());
                int _6899 = _6898.x;
                uint4 _6913 = uint4((_73.read(uint2(int2(spvSMod(_6817, _6899), _6817 / _6899)), 0) * 255.0) + float4(0.5));
                float _6872 = as_type<float>(((_6913.x | (_6913.y << 8u)) | (_6913.z << 16u)) | (_6913.w << 24u));
                int _6803 = in.m_463 + 16;
                int2 _6955 = int2(_73.get_width(), _73.get_height());
                int _6956 = _6955.x;
                uint4 _6970 = uint4((_73.read(uint2(int2(spvSMod(_6803, _6956), _6803 / _6956)), 0) * 255.0) + float4(0.5));
                float _6929 = as_type<float>(((_6970.x | (_6970.y << 8u)) | (_6970.z << 16u)) | (_6970.w << 24u));
                int _6921 = in.m_463 + 17;
                int2 _7002 = int2(_73.get_width(), _73.get_height());
                int _7003 = _7002.x;
                uint4 _7017 = uint4((_73.read(uint2(int2(spvSMod(_6921, _7003), _6921 / _7003)), 0) * 255.0) + float4(0.5));
                float _6976 = as_type<float>(((_7017.x | (_7017.y << 8u)) | (_7017.z << 16u)) | (_7017.w << 24u));
                bool _9530;
                do
                {
                    bool _7034 = any(_5957 < _6283.xy);
                    bool _7043;
                    if (!_7034)
                    {
                        _7043 = any(_5957 >= _6283.zw);
                    }
                    else
                    {
                        _7043 = _7034;
                    }
                    if (_7043)
                    {
                        _9530 = false;
                        break;
                    }
                    float2 _7051 = (_6283.zw - _6283.xy) * 0.5;
                    float2 _7057 = _5957 - (_6283.xy + _7051);
                    float _9529;
                    if (_7057.y < 0.0)
                    {
                        _9529 = (_7057.x < 0.0) ? _6825 : _6872;
                    }
                    else
                    {
                        _9529 = (_7057.x < 0.0) ? _6976 : _6929;
                    }
                    float2 _7095 = fast::max((abs(_7057) - _7051) + float2(_9529), float2(0.0));
                    _9530 = dot(_7095, _7095) <= (_9529 * _9529);
                    break;
                } while(false);
                if (!_9530)
                {
                    _9541 = false;
                    break;
                }
                if (_770 != 2)
                {
                    _9541 = true;
                    break;
                }
                int _4921 = in.m_463 + 18;
                int2 _7136 = int2(_73.get_width(), _73.get_height());
                int _7137 = _7136.x;
                uint4 _7151 = uint4((_73.read(uint2(int2(spvSMod(_4921, _7137), _4921 / _7137)), 0) * 255.0) + float4(0.5));
                float _7110 = as_type<float>(((_7151.x | (_7151.y << 8u)) | (_7151.z << 16u)) | (_7151.w << 24u));
                float _4926 = -_7110;
                float4 _4930 = _6283 + float4(_7110, _7110, _4926, _4926);
                float4 _4936 = fast::max(float4(_6825, _6872, _6929, _6976) - float4(_7110), float4(0.0));
                bool _9534;
                do
                {
                    float2 _7166 = _4930.xy;
                    bool _7168 = any(_5957 < _7166);
                    bool _7177;
                    if (!_7168)
                    {
                        _7177 = any(_5957 >= _4930.zw);
                    }
                    else
                    {
                        _7177 = _7168;
                    }
                    if (_7177)
                    {
                        _9534 = false;
                        break;
                    }
                    float2 _7185 = (_4930.zw - _7166) * 0.5;
                    float2 _7191 = _5957 - (_7166 + _7185);
                    float _9533;
                    if (_7191.y < 0.0)
                    {
                        float _9532;
                        if (_7191.x < 0.0)
                        {
                            _9532 = _4936.x;
                        }
                        else
                        {
                            _9532 = _4936.y;
                        }
                        _9533 = _9532;
                    }
                    else
                    {
                        float _9531;
                        if (_7191.x < 0.0)
                        {
                            _9531 = _4936.w;
                        }
                        else
                        {
                            _9531 = _4936.z;
                        }
                        _9533 = _9531;
                    }
                    float2 _7229 = fast::max((abs(_7191) - _7185) + float2(_9533), float2(0.0));
                    _9534 = dot(_7229, _7229) <= (_9533 * _9533);
                    break;
                } while(false);
                _9541 = !_9534;
                break;
            } while(false);
            if (_9541)
            {
                _9636 = _9473 + 0.25;
            }
            else
            {
                _9636 = _9473;
            }
        }
        if (_9473 == 0.0)
        {
            discard_fragment();
        }
        int _1020 = in.m_463 + 2;
        int2 _7264 = int2(_73.get_width(), _73.get_height());
        int _7265 = _7264.x;
        uint4 _7279 = uint4((_73.read(uint2(int2(spvSMod(_1020, _7265), _1020 / _7265)), 0) * 255.0) + float4(0.5));
        int _1023 = int(((_7279.x | (_7279.y << 8u)) | (_7279.z << 16u)) | (_7279.w << 24u));
        float4 _9485;
        do
        {
            int2 _7481 = int2(_73.get_width(), _73.get_height());
            int _7482 = _7481.x;
            uint4 _7496 = uint4((_73.read(uint2(int2(spvSMod(_1023, _7482), _1023 / _7482)), 0) * 255.0) + float4(0.5));
            int _7311 = int(((_7496.x | (_7496.y << 8u)) | (_7496.z << 16u)) | (_7496.w << 24u));
            if (_7311 == 0)
            {
                int _7316 = _1023 + 1;
                int2 _7510 = int2(_73.get_width(), _73.get_height());
                int _7511 = _7510.x;
                _9485 = float4(uint4((_73.read(uint2(int2(spvSMod(_7316, _7511), _7316 / _7511)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            int _7321 = _1023 + 1;
            int2 _7567 = int2(_73.get_width(), _73.get_height());
            int _7568 = _7567.x;
            uint4 _7582 = uint4((_73.read(uint2(int2(spvSMod(_7321, _7568), _7321 / _7568)), 0) * 255.0) + float4(0.5));
            int _7533 = _1023 + 2;
            int2 _7614 = int2(_73.get_width(), _73.get_height());
            int _7615 = _7614.x;
            uint4 _7629 = uint4((_73.read(uint2(int2(spvSMod(_7533, _7615), _7533 / _7615)), 0) * 255.0) + float4(0.5));
            float2 _7323 = in.m_292 - float2(as_type<float>(((_7582.x | (_7582.y << 8u)) | (_7582.z << 16u)) | (_7582.w << 24u)), as_type<float>(((_7629.x | (_7629.y << 8u)) | (_7629.z << 16u)) | (_7629.w << 24u)));
            int _7325 = _1023 + 3;
            int2 _7671 = int2(_73.get_width(), _73.get_height());
            int _7672 = _7671.x;
            uint4 _7686 = uint4((_73.read(uint2(int2(spvSMod(_7325, _7672), _7325 / _7672)), 0) * 255.0) + float4(0.5));
            float _7645 = as_type<float>(((_7686.x | (_7686.y << 8u)) | (_7686.z << 16u)) | (_7686.w << 24u));
            int _7637 = _1023 + 4;
            int2 _7718 = int2(_73.get_width(), _73.get_height());
            int _7719 = _7718.x;
            uint4 _7733 = uint4((_73.read(uint2(int2(spvSMod(_7637, _7719), _7637 / _7719)), 0) * 255.0) + float4(0.5));
            float _9474;
            if (_7311 == 1)
            {
                _9474 = dot(_7323, float2(_7645, as_type<float>(((_7733.x | (_7733.y << 8u)) | (_7733.z << 16u)) | (_7733.w << 24u))));
            }
            else
            {
                float _9475;
                if (_7311 == 2)
                {
                    _9475 = length(_7323) * _7645;
                }
                else
                {
                    _9475 = fract(((precise::atan2(_7323.y, _7323.x) * 0.15915493667125701904296875) + 0.5) - _7645);
                }
                _9474 = _9475;
            }
            int _7357 = _1023 + 5;
            int2 _7759 = int2(_73.get_width(), _73.get_height());
            int _7760 = _7759.x;
            uint4 _7774 = uint4((_73.read(uint2(int2(spvSMod(_7357, _7760), _7357 / _7760)), 0) * 255.0) + float4(0.5));
            int _7359 = int(((_7774.x | (_7774.y << 8u)) | (_7774.z << 16u)) | (_7774.w << 24u));
            float _9476;
            if (_7359 == 1)
            {
                _9476 = fract(_9474);
            }
            else
            {
                _9476 = _9474;
            }
            float _9477;
            if (_7359 == 2)
            {
                _9477 = 1.0 - abs(mod(_9476, 2.0) - 1.0);
            }
            else
            {
                _9477 = _9476;
            }
            int _7376 = _1023 + 6;
            int2 _7800 = int2(_73.get_width(), _73.get_height());
            int _7801 = _7800.x;
            uint4 _7815 = uint4((_73.read(uint2(int2(spvSMod(_7376, _7801), _7376 / _7801)), 0) * 255.0) + float4(0.5));
            int _7378 = int(((_7815.x | (_7815.y << 8u)) | (_7815.z << 16u)) | (_7815.w << 24u));
            int _7380 = _1023 + 7;
            if (_7378 == 0)
            {
                _9485 = float4(0.0);
                break;
            }
            if ((_7378 == 1) || (_9477 <= 0.0))
            {
                int _7392 = _1023 + 8;
                int2 _7829 = int2(_73.get_width(), _73.get_height());
                int _7830 = _7829.x;
                _9485 = float4(uint4((_73.read(uint2(int2(spvSMod(_7392, _7830), _7392 / _7830)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            if (_9477 >= 1.0)
            {
                int _7402 = (_7380 + (2 * _7378)) - 1;
                int2 _7858 = int2(_73.get_width(), _73.get_height());
                int _7859 = _7858.x;
                _9485 = float4(uint4((_73.read(uint2(int2(spvSMod(_7402, _7859), _7402 / _7859)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            int _9480;
            _9480 = _7380;
            int _9478 = 1;
            for (;;)
            {
                bool _7410 = _9478 < (_7378 - 1);
                bool _7418;
                if (_7410)
                {
                    int _7414 = _9480 + 2;
                    int2 _7905 = int2(_73.get_width(), _73.get_height());
                    int _7906 = _7905.x;
                    uint4 _7920 = uint4((_73.read(uint2(int2(spvSMod(_7414, _7906), _7414 / _7906)), 0) * 255.0) + float4(0.5));
                    _7418 = _9477 > as_type<float>(((_7920.x | (_7920.y << 8u)) | (_7920.z << 16u)) | (_7920.w << 24u));
                }
                else
                {
                    _7418 = _7410;
                }
                if (_7418)
                {
                    _9480 += 2;
                    _9478++;
                    continue;
                }
                else
                {
                    break;
                }
            }
            int2 _7952 = int2(_73.get_width(), _73.get_height());
            int _7953 = _7952.x;
            uint4 _7967 = uint4((_73.read(uint2(int2(spvSMod(_9480, _7953), _9480 / _7953)), 0) * 255.0) + float4(0.5));
            float _7926 = as_type<float>(((_7967.x | (_7967.y << 8u)) | (_7967.z << 16u)) | (_7967.w << 24u));
            int _7429 = _9480 + 2;
            int2 _7999 = int2(_73.get_width(), _73.get_height());
            int _8000 = _7999.x;
            uint4 _8014 = uint4((_73.read(uint2(int2(spvSMod(_7429, _8000), _7429 / _8000)), 0) * 255.0) + float4(0.5));
            float _7973 = as_type<float>(((_8014.x | (_8014.y << 8u)) | (_8014.z << 16u)) | (_8014.w << 24u));
            int _7432 = _9480 + 1;
            int2 _8028 = int2(_73.get_width(), _73.get_height());
            int _8029 = _8028.x;
            int _7435 = _9480 + 3;
            int2 _8057 = int2(_73.get_width(), _73.get_height());
            int _8058 = _8057.x;
            float _9483;
            if (_7973 > _7926)
            {
                _9483 = fast::clamp((_9477 - _7926) / (_7973 - _7926), 0.0, 1.0);
            }
            else
            {
                _9483 = 0.0;
            }
            _9485 = mix(float4(uint4((_73.read(uint2(int2(spvSMod(_7432, _8029), _7432 / _8029)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_73.read(uint2(int2(spvSMod(_7435, _8058), _7435 / _8058)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_9483));
            break;
        } while(false);
        bool _1027 = _770 == 4;
        float4 _9486;
        if (_1027 || (_770 == 5))
        {
            int2 _8128 = int2(_73.get_width(), _73.get_height());
            int _8129 = _8128.x;
            uint4 _8143 = uint4((_73.read(uint2(int2(spvSMod(_866, _8129), _866 / _8129)), 0) * 255.0) + float4(0.5));
            int _8094 = in.m_463 + 11;
            int2 _8175 = int2(_73.get_width(), _73.get_height());
            int _8176 = _8175.x;
            uint4 _8190 = uint4((_73.read(uint2(int2(spvSMod(_8094, _8176), _8094 / _8176)), 0) * 255.0) + float4(0.5));
            int _8080 = in.m_463 + 12;
            int2 _8232 = int2(_73.get_width(), _73.get_height());
            int _8233 = _8232.x;
            uint4 _8247 = uint4((_73.read(uint2(int2(spvSMod(_8080, _8233), _8080 / _8233)), 0) * 255.0) + float4(0.5));
            int _8198 = in.m_463 + 13;
            int2 _8279 = int2(_73.get_width(), _73.get_height());
            int _8280 = _8279.x;
            uint4 _8294 = uint4((_73.read(uint2(int2(spvSMod(_8198, _8280), _8198 / _8280)), 0) * 255.0) + float4(0.5));
            float4 _8086 = float4(as_type<float>(((_8143.x | (_8143.y << 8u)) | (_8143.z << 16u)) | (_8143.w << 24u)), as_type<float>(((_8190.x | (_8190.y << 8u)) | (_8190.z << 16u)) | (_8190.w << 24u)), as_type<float>(((_8247.x | (_8247.y << 8u)) | (_8247.z << 16u)) | (_8247.w << 24u)), as_type<float>(((_8294.x | (_8294.y << 8u)) | (_8294.z << 16u)) | (_8294.w << 24u)));
            int _1039 = in.m_463 + 14;
            int2 _8350 = int2(_73.get_width(), _73.get_height());
            int _8351 = _8350.x;
            uint4 _8365 = uint4((_73.read(uint2(int2(spvSMod(_1039, _8351), _1039 / _8351)), 0) * 255.0) + float4(0.5));
            int _8316 = in.m_463 + 15;
            int2 _8397 = int2(_73.get_width(), _73.get_height());
            int _8398 = _8397.x;
            uint4 _8412 = uint4((_73.read(uint2(int2(spvSMod(_8316, _8398), _8316 / _8398)), 0) * 255.0) + float4(0.5));
            int _8302 = in.m_463 + 16;
            int2 _8454 = int2(_73.get_width(), _73.get_height());
            int _8455 = _8454.x;
            uint4 _8469 = uint4((_73.read(uint2(int2(spvSMod(_8302, _8455), _8302 / _8455)), 0) * 255.0) + float4(0.5));
            int _8420 = in.m_463 + 17;
            int2 _8501 = int2(_73.get_width(), _73.get_height());
            int _8502 = _8501.x;
            uint4 _8516 = uint4((_73.read(uint2(int2(spvSMod(_8420, _8502), _8420 / _8502)), 0) * 255.0) + float4(0.5));
            float4 _8308 = float4(as_type<float>(((_8365.x | (_8365.y << 8u)) | (_8365.z << 16u)) | (_8365.w << 24u)), as_type<float>(((_8412.x | (_8412.y << 8u)) | (_8412.z << 16u)) | (_8412.w << 24u)), as_type<float>(((_8469.x | (_8469.y << 8u)) | (_8469.z << 16u)) | (_8469.w << 24u)), as_type<float>(((_8516.x | (_8516.y << 8u)) | (_8516.z << 16u)) | (_8516.w << 24u)));
            int _1044 = in.m_463 + 4;
            int2 _8579 = int2(_73.get_width(), _73.get_height());
            int _8580 = _8579.x;
            uint4 _8594 = uint4((_73.read(uint2(int2(spvSMod(_1044, _8580), _1044 / _8580)), 0) * 255.0) + float4(0.5));
            int _8545 = in.m_463 + 5;
            int2 _8626 = int2(_73.get_width(), _73.get_height());
            int _8627 = _8626.x;
            uint4 _8641 = uint4((_73.read(uint2(int2(spvSMod(_8545, _8627), _8545 / _8627)), 0) * 255.0) + float4(0.5));
            int _8528 = in.m_463 + 6;
            int2 _8683 = int2(_73.get_width(), _73.get_height());
            int _8684 = _8683.x;
            uint4 _8698 = uint4((_73.read(uint2(int2(spvSMod(_8528, _8684), _8528 / _8684)), 0) * 255.0) + float4(0.5));
            int _8649 = in.m_463 + 7;
            int2 _8730 = int2(_73.get_width(), _73.get_height());
            int _8731 = _8730.x;
            uint4 _8745 = uint4((_73.read(uint2(int2(spvSMod(_8649, _8731), _8649 / _8731)), 0) * 255.0) + float4(0.5));
            int _8535 = in.m_463 + 8;
            int2 _8787 = int2(_73.get_width(), _73.get_height());
            int _8788 = _8787.x;
            uint4 _8802 = uint4((_73.read(uint2(int2(spvSMod(_8535, _8788), _8535 / _8788)), 0) * 255.0) + float4(0.5));
            int _8753 = in.m_463 + 9;
            int2 _8834 = int2(_73.get_width(), _73.get_height());
            int _8835 = _8834.x;
            uint4 _8849 = uint4((_73.read(uint2(int2(spvSMod(_8753, _8835), _8753 / _8835)), 0) * 255.0) + float4(0.5));
            float2 _1051 = (((float2(as_type<float>(((_8594.x | (_8594.y << 8u)) | (_8594.z << 16u)) | (_8594.w << 24u)), as_type<float>(((_8641.x | (_8641.y << 8u)) | (_8641.z << 16u)) | (_8641.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_8698.x | (_8698.y << 8u)) | (_8698.z << 16u)) | (_8698.w << 24u)), as_type<float>(((_8745.x | (_8745.y << 8u)) | (_8745.z << 16u)) | (_8745.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_8802.x | (_8802.y << 8u)) | (_8802.z << 16u)) | (_8802.w << 24u)), as_type<float>(((_8849.x | (_8849.y << 8u)) | (_8849.z << 16u)) | (_8849.w << 24u)))) - _8086.xy;
            float4 _1067 = _1059.sample(_1059Smplr, mix(_8308.xy, _8308.zw, _1051 / (_8086.zw - _8086.xy)));
            float4 _9487;
            if (_1027)
            {
                _9487 = _9485 * _1067;
            }
            else
            {
                float4 _9466 = _9485;
                _9466.w = _9485.w * _1067.w;
                _9487 = _9466;
            }
            _9486 = _9487;
        }
        else
        {
            _9486 = _9485;
        }
        int _1087 = in.m_463 + 3;
        int2 _8881 = int2(_73.get_width(), _73.get_height());
        int _8882 = _8881.x;
        uint4 _8896 = uint4((_73.read(uint2(int2(spvSMod(_1087, _8882), _1087 / _8882)), 0) * 255.0) + float4(0.5));
        out.m_860 = float4(_9486.xyz, (_9486.w * as_type<float>(((_8896.x | (_8896.y << 8u)) | (_8896.z << 16u)) | (_8896.w << 24u))) * _9473);
        break;
    } while(false);
    return out;
}

