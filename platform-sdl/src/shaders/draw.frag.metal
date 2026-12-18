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

constant bool _17763 = {};

struct main0_out
{
    float4 m_966 [[color(0)]];
};

struct main0_in
{
    float2 m_292 [[user(locn0)]];
    int m_463 [[user(locn1)]];
};

fragment main0_out main0(main0_in in [[stage_in]], texture2d<float> _73 [[texture(0)]], texture2d<float> _1281 [[texture(1)]], sampler _73Smplr [[sampler(0)]], sampler _1281Smplr [[sampler(1)]])
{
    main0_out out = {};
    do
    {
        int2 _1554 = int2(_73.get_width(), _73.get_height());
        int _1555 = _1554.x;
        uint4 _1569 = uint4((_73.read(uint2(int2(spvSMod(in.m_463, _1555), in.m_463 / _1555)), 0) * 255.0) + float4(0.5));
        int _877 = int(((_1569.x | (_1569.y << 8u)) | (_1569.z << 16u)) | (_1569.w << 24u));
        bool _879 = _877 == 0;
        bool _888;
        if (_879)
        {
            int _883 = in.m_463 + 1;
            int2 _1595 = int2(_73.get_width(), _73.get_height());
            int _1596 = _1595.x;
            uint4 _1610 = uint4((_73.read(uint2(int2(spvSMod(_883, _1596), _883 / _1596)), 0) * 255.0) + float4(0.5));
            _888 = int(((_1610.x | (_1610.y << 8u)) | (_1610.z << 16u)) | (_1610.w << 24u)) == 0;
        }
        else
        {
            _888 = _879;
        }
        if (_888)
        {
            int _893 = in.m_463 + 2;
            int2 _1636 = int2(_73.get_width(), _73.get_height());
            int _1637 = _1636.x;
            uint4 _1651 = uint4((_73.read(uint2(int2(spvSMod(_893, _1637), _893 / _1637)), 0) * 255.0) + float4(0.5));
            int _896 = int(((_1651.x | (_1651.y << 8u)) | (_1651.z << 16u)) | (_1651.w << 24u));
            int2 _1677 = int2(_73.get_width(), _73.get_height());
            int _1678 = _1677.x;
            uint4 _1692 = uint4((_73.read(uint2(int2(spvSMod(_896, _1678), _896 / _1678)), 0) * 255.0) + float4(0.5));
            if (int(((_1692.x | (_1692.y << 8u)) | (_1692.z << 16u)) | (_1692.w << 24u)) == 0)
            {
                int _906 = in.m_463 + 10;
                int2 _1748 = int2(_73.get_width(), _73.get_height());
                int _1749 = _1748.x;
                uint4 _1763 = uint4((_73.read(uint2(int2(spvSMod(_906, _1749), _906 / _1749)), 0) * 255.0) + float4(0.5));
                int _1714 = in.m_463 + 11;
                int2 _1795 = int2(_73.get_width(), _73.get_height());
                int _1796 = _1795.x;
                uint4 _1810 = uint4((_73.read(uint2(int2(spvSMod(_1714, _1796), _1714 / _1796)), 0) * 255.0) + float4(0.5));
                int _1700 = in.m_463 + 12;
                int2 _1852 = int2(_73.get_width(), _73.get_height());
                int _1853 = _1852.x;
                uint4 _1867 = uint4((_73.read(uint2(int2(spvSMod(_1700, _1853), _1700 / _1853)), 0) * 255.0) + float4(0.5));
                int _1818 = in.m_463 + 13;
                int2 _1899 = int2(_73.get_width(), _73.get_height());
                int _1900 = _1899.x;
                uint4 _1914 = uint4((_73.read(uint2(int2(spvSMod(_1818, _1900), _1818 / _1900)), 0) * 255.0) + float4(0.5));
                float4 _1706 = float4(as_type<float>(((_1763.x | (_1763.y << 8u)) | (_1763.z << 16u)) | (_1763.w << 24u)), as_type<float>(((_1810.x | (_1810.y << 8u)) | (_1810.z << 16u)) | (_1810.w << 24u)), as_type<float>(((_1867.x | (_1867.y << 8u)) | (_1867.z << 16u)) | (_1867.w << 24u)), as_type<float>(((_1914.x | (_1914.y << 8u)) | (_1914.z << 16u)) | (_1914.w << 24u)));
                int _911 = in.m_463 + 4;
                int2 _1977 = int2(_73.get_width(), _73.get_height());
                int _1978 = _1977.x;
                uint4 _1992 = uint4((_73.read(uint2(int2(spvSMod(_911, _1978), _911 / _1978)), 0) * 255.0) + float4(0.5));
                int _1943 = in.m_463 + 5;
                int2 _2024 = int2(_73.get_width(), _73.get_height());
                int _2025 = _2024.x;
                uint4 _2039 = uint4((_73.read(uint2(int2(spvSMod(_1943, _2025), _1943 / _2025)), 0) * 255.0) + float4(0.5));
                int _1926 = in.m_463 + 6;
                int2 _2081 = int2(_73.get_width(), _73.get_height());
                int _2082 = _2081.x;
                uint4 _2096 = uint4((_73.read(uint2(int2(spvSMod(_1926, _2082), _1926 / _2082)), 0) * 255.0) + float4(0.5));
                int _2047 = in.m_463 + 7;
                int2 _2128 = int2(_73.get_width(), _73.get_height());
                int _2129 = _2128.x;
                uint4 _2143 = uint4((_73.read(uint2(int2(spvSMod(_2047, _2129), _2047 / _2129)), 0) * 255.0) + float4(0.5));
                int _1933 = in.m_463 + 8;
                int2 _2185 = int2(_73.get_width(), _73.get_height());
                int _2186 = _2185.x;
                uint4 _2200 = uint4((_73.read(uint2(int2(spvSMod(_1933, _2186), _1933 / _2186)), 0) * 255.0) + float4(0.5));
                int _2151 = in.m_463 + 9;
                int2 _2232 = int2(_73.get_width(), _73.get_height());
                int _2233 = _2232.x;
                uint4 _2247 = uint4((_73.read(uint2(int2(spvSMod(_2151, _2233), _2151 / _2233)), 0) * 255.0) + float4(0.5));
                float2 _1935 = ((float2(as_type<float>(((_1992.x | (_1992.y << 8u)) | (_1992.z << 16u)) | (_1992.w << 24u)), as_type<float>(((_2039.x | (_2039.y << 8u)) | (_2039.z << 16u)) | (_2039.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_2096.x | (_2096.y << 8u)) | (_2096.z << 16u)) | (_2096.w << 24u)), as_type<float>(((_2143.x | (_2143.y << 8u)) | (_2143.z << 16u)) | (_2143.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_2200.x | (_2200.y << 8u)) | (_2200.z << 16u)) | (_2200.w << 24u)), as_type<float>(((_2247.x | (_2247.y << 8u)) | (_2247.z << 16u)) | (_2247.w << 24u)));
                bool _920 = all(_1935 >= _1706.xy);
                bool _928;
                if (_920)
                {
                    _928 = all(_1935 < _1706.zw);
                }
                else
                {
                    _928 = _920;
                }
                if (_928)
                {
                    int _933 = _896 + 1;
                    int2 _2261 = int2(_73.get_width(), _73.get_height());
                    int _2262 = _2261.x;
                    float4 _2255 = float4(uint4((_73.read(uint2(int2(spvSMod(_933, _2262), _933 / _2262)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    float2 _950 = fast::clamp(fast::min(_1935 - _1706.xy, _1706.zw - _1935) + float2(0.5), float2(0.0), float2(1.0));
                    int _952 = in.m_463 + 3;
                    int2 _2308 = int2(_73.get_width(), _73.get_height());
                    int _2309 = _2308.x;
                    uint4 _2323 = uint4((_73.read(uint2(int2(spvSMod(_952, _2309), _952 / _2309)), 0) * 255.0) + float4(0.5));
                    _2255.w = _2255.w * ((as_type<float>(((_2323.x | (_2323.y << 8u)) | (_2323.z << 16u)) | (_2323.w << 24u)) * _950.x) * _950.y);
                    out.m_966 = _2255;
                    break;
                }
                discard_fragment();
            }
        }
        int _972 = in.m_463 + 10;
        if (_877 == 2)
        {
            int _979 = in.m_463 + 4;
            int2 _2386 = int2(_73.get_width(), _73.get_height());
            int _2387 = _2386.x;
            uint4 _2401 = uint4((_73.read(uint2(int2(spvSMod(_979, _2387), _979 / _2387)), 0) * 255.0) + float4(0.5));
            int _2352 = in.m_463 + 5;
            int2 _2433 = int2(_73.get_width(), _73.get_height());
            int _2434 = _2433.x;
            uint4 _2448 = uint4((_73.read(uint2(int2(spvSMod(_2352, _2434), _2352 / _2434)), 0) * 255.0) + float4(0.5));
            int _2335 = in.m_463 + 6;
            int2 _2490 = int2(_73.get_width(), _73.get_height());
            int _2491 = _2490.x;
            uint4 _2505 = uint4((_73.read(uint2(int2(spvSMod(_2335, _2491), _2335 / _2491)), 0) * 255.0) + float4(0.5));
            int _2456 = in.m_463 + 7;
            int2 _2537 = int2(_73.get_width(), _73.get_height());
            int _2538 = _2537.x;
            uint4 _2552 = uint4((_73.read(uint2(int2(spvSMod(_2456, _2538), _2456 / _2538)), 0) * 255.0) + float4(0.5));
            int _2342 = in.m_463 + 8;
            int2 _2594 = int2(_73.get_width(), _73.get_height());
            int _2595 = _2594.x;
            uint4 _2609 = uint4((_73.read(uint2(int2(spvSMod(_2342, _2595), _2342 / _2595)), 0) * 255.0) + float4(0.5));
            int _2560 = in.m_463 + 9;
            int2 _2641 = int2(_73.get_width(), _73.get_height());
            int _2642 = _2641.x;
            uint4 _2656 = uint4((_73.read(uint2(int2(spvSMod(_2560, _2642), _2560 / _2642)), 0) * 255.0) + float4(0.5));
            float2 _2344 = ((float2(as_type<float>(((_2401.x | (_2401.y << 8u)) | (_2401.z << 16u)) | (_2401.w << 24u)), as_type<float>(((_2448.x | (_2448.y << 8u)) | (_2448.z << 16u)) | (_2448.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_2505.x | (_2505.y << 8u)) | (_2505.z << 16u)) | (_2505.w << 24u)), as_type<float>(((_2552.x | (_2552.y << 8u)) | (_2552.z << 16u)) | (_2552.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_2609.x | (_2609.y << 8u)) | (_2609.z << 16u)) | (_2609.w << 24u)), as_type<float>(((_2656.x | (_2656.y << 8u)) | (_2656.z << 16u)) | (_2656.w << 24u)));
            bool _18008;
            do
            {
                int _2683 = in.m_463 + 1;
                int2 _2832 = int2(_73.get_width(), _73.get_height());
                int _2833 = _2832.x;
                uint4 _2847 = uint4((_73.read(uint2(int2(spvSMod(_2683, _2833), _2683 / _2833)), 0) * 255.0) + float4(0.5));
                int _2685 = int(((_2847.x | (_2847.y << 8u)) | (_2847.z << 16u)) | (_2847.w << 24u));
                bool _17998;
                bool _18009;
                int _17982 = _2685;
                for (;;)
                {
                    if (_17982 != 0)
                    {
                        int _2692 = _17982 + 2;
                        int2 _2910 = int2(_73.get_width(), _73.get_height());
                        int _2911 = _2910.x;
                        uint4 _2925 = uint4((_73.read(uint2(int2(spvSMod(_2692, _2911), _2692 / _2911)), 0) * 255.0) + float4(0.5));
                        int _2876 = _17982 + 3;
                        int2 _2957 = int2(_73.get_width(), _73.get_height());
                        int _2958 = _2957.x;
                        uint4 _2972 = uint4((_73.read(uint2(int2(spvSMod(_2876, _2958), _2876 / _2958)), 0) * 255.0) + float4(0.5));
                        int _2859 = _17982 + 4;
                        int2 _3014 = int2(_73.get_width(), _73.get_height());
                        int _3015 = _3014.x;
                        uint4 _3029 = uint4((_73.read(uint2(int2(spvSMod(_2859, _3015), _2859 / _3015)), 0) * 255.0) + float4(0.5));
                        int _2980 = _17982 + 5;
                        int2 _3061 = int2(_73.get_width(), _73.get_height());
                        int _3062 = _3061.x;
                        uint4 _3076 = uint4((_73.read(uint2(int2(spvSMod(_2980, _3062), _2980 / _3062)), 0) * 255.0) + float4(0.5));
                        int _2866 = _17982 + 6;
                        int2 _3118 = int2(_73.get_width(), _73.get_height());
                        int _3119 = _3118.x;
                        uint4 _3133 = uint4((_73.read(uint2(int2(spvSMod(_2866, _3119), _2866 / _3119)), 0) * 255.0) + float4(0.5));
                        int _3084 = _17982 + 7;
                        int2 _3165 = int2(_73.get_width(), _73.get_height());
                        int _3166 = _3165.x;
                        uint4 _3180 = uint4((_73.read(uint2(int2(spvSMod(_3084, _3166), _3084 / _3166)), 0) * 255.0) + float4(0.5));
                        float2 _2868 = ((float2(as_type<float>(((_2925.x | (_2925.y << 8u)) | (_2925.z << 16u)) | (_2925.w << 24u)), as_type<float>(((_2972.x | (_2972.y << 8u)) | (_2972.z << 16u)) | (_2972.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_3029.x | (_3029.y << 8u)) | (_3029.z << 16u)) | (_3029.w << 24u)), as_type<float>(((_3076.x | (_3076.y << 8u)) | (_3076.z << 16u)) | (_3076.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_3133.x | (_3133.y << 8u)) | (_3133.z << 16u)) | (_3133.w << 24u)), as_type<float>(((_3180.x | (_3180.y << 8u)) | (_3180.z << 16u)) | (_3180.w << 24u)));
                        int _2696 = _17982 + 1;
                        int2 _3206 = int2(_73.get_width(), _73.get_height());
                        int _3207 = _3206.x;
                        uint4 _3221 = uint4((_73.read(uint2(int2(spvSMod(_2696, _3207), _2696 / _3207)), 0) * 255.0) + float4(0.5));
                        if (int(((_3221.x | (_3221.y << 8u)) | (_3221.z << 16u)) | (_3221.w << 24u)) == 1)
                        {
                            int _2702 = _17982 + 9;
                            int2 _3247 = int2(_73.get_width(), _73.get_height());
                            int _3248 = _3247.x;
                            uint4 _3262 = uint4((_73.read(uint2(int2(spvSMod(_2702, _3248), _2702 / _3248)), 0) * 255.0) + float4(0.5));
                            int _2704 = int(((_3262.x | (_3262.y << 8u)) | (_3262.z << 16u)) | (_3262.w << 24u));
                            int _2706 = _17982 + 10;
                            int _17989;
                            _17989 = 0;
                            int _18090;
                            for (int _17987 = _2706; _17987 < (_2706 + (_2704 * 4)); _17989 = _18090, _17987 += 4)
                            {
                                int2 _3318 = int2(_73.get_width(), _73.get_height());
                                int _3319 = _3318.x;
                                uint4 _3333 = uint4((_73.read(uint2(int2(spvSMod(_17987, _3319), _17987 / _3319)), 0) * 255.0) + float4(0.5));
                                float _3292 = as_type<float>(((_3333.x | (_3333.y << 8u)) | (_3333.z << 16u)) | (_3333.w << 24u));
                                int _3284 = _17987 + 1;
                                int2 _3365 = int2(_73.get_width(), _73.get_height());
                                int _3366 = _3365.x;
                                uint4 _3380 = uint4((_73.read(uint2(int2(spvSMod(_3284, _3366), _3284 / _3366)), 0) * 255.0) + float4(0.5));
                                float _3339 = as_type<float>(((_3380.x | (_3380.y << 8u)) | (_3380.z << 16u)) | (_3380.w << 24u));
                                int _3270 = _17987 + 2;
                                int2 _3422 = int2(_73.get_width(), _73.get_height());
                                int _3423 = _3422.x;
                                uint4 _3437 = uint4((_73.read(uint2(int2(spvSMod(_3270, _3423), _3270 / _3423)), 0) * 255.0) + float4(0.5));
                                int _3388 = _17987 + 3;
                                int2 _3469 = int2(_73.get_width(), _73.get_height());
                                int _3470 = _3469.x;
                                uint4 _3484 = uint4((_73.read(uint2(int2(spvSMod(_3388, _3470), _3388 / _3470)), 0) * 255.0) + float4(0.5));
                                float _3443 = as_type<float>(((_3484.x | (_3484.y << 8u)) | (_3484.z << 16u)) | (_3484.w << 24u));
                                bool _2729 = (_3339 <= _2868.y) != (_3443 <= _2868.y);
                                bool _2755;
                                if (_2729)
                                {
                                    _2755 = (_3292 + (((_2868.y - _3339) * (as_type<float>(((_3437.x | (_3437.y << 8u)) | (_3437.z << 16u)) | (_3437.w << 24u)) - _3292)) / (_3443 - _3339))) > _2868.x;
                                }
                                else
                                {
                                    _2755 = _2729;
                                }
                                if (_2755)
                                {
                                    _18090 = _17989 + ((_3443 > _3339) ? 1 : (-1));
                                }
                                else
                                {
                                    _18090 = _17989;
                                }
                            }
                            int _2771 = _17982 + 8;
                            int2 _3510 = int2(_73.get_width(), _73.get_height());
                            int _3511 = _3510.x;
                            uint4 _3525 = uint4((_73.read(uint2(int2(spvSMod(_2771, _3511), _2771 / _3511)), 0) * 255.0) + float4(0.5));
                            bool _17990;
                            if ((((_3525.x | (_3525.y << 8u)) | (_3525.z << 16u)) | (_3525.w << 24u)) == 0u)
                            {
                                _17990 = _17989 == 0;
                            }
                            else
                            {
                                _17990 = (_17989 & 1) == 0;
                            }
                            if (_17990)
                            {
                                _18009 = false;
                                _17998 = true;
                                break;
                            }
                        }
                        else
                        {
                            int _2787 = _17982 + 8;
                            int2 _3581 = int2(_73.get_width(), _73.get_height());
                            int _3582 = _3581.x;
                            uint4 _3596 = uint4((_73.read(uint2(int2(spvSMod(_2787, _3582), _2787 / _3582)), 0) * 255.0) + float4(0.5));
                            int _3547 = _17982 + 9;
                            int2 _3628 = int2(_73.get_width(), _73.get_height());
                            int _3629 = _3628.x;
                            uint4 _3643 = uint4((_73.read(uint2(int2(spvSMod(_3547, _3629), _3547 / _3629)), 0) * 255.0) + float4(0.5));
                            int _3533 = _17982 + 10;
                            int2 _3685 = int2(_73.get_width(), _73.get_height());
                            int _3686 = _3685.x;
                            uint4 _3700 = uint4((_73.read(uint2(int2(spvSMod(_3533, _3686), _3533 / _3686)), 0) * 255.0) + float4(0.5));
                            int _3651 = _17982 + 11;
                            int2 _3732 = int2(_73.get_width(), _73.get_height());
                            int _3733 = _3732.x;
                            uint4 _3747 = uint4((_73.read(uint2(int2(spvSMod(_3651, _3733), _3651 / _3733)), 0) * 255.0) + float4(0.5));
                            float4 _3539 = float4(as_type<float>(((_3596.x | (_3596.y << 8u)) | (_3596.z << 16u)) | (_3596.w << 24u)), as_type<float>(((_3643.x | (_3643.y << 8u)) | (_3643.z << 16u)) | (_3643.w << 24u)), as_type<float>(((_3700.x | (_3700.y << 8u)) | (_3700.z << 16u)) | (_3700.w << 24u)), as_type<float>(((_3747.x | (_3747.y << 8u)) | (_3747.z << 16u)) | (_3747.w << 24u)));
                            int _2790 = _17982 + 12;
                            int2 _3803 = int2(_73.get_width(), _73.get_height());
                            int _3804 = _3803.x;
                            uint4 _3818 = uint4((_73.read(uint2(int2(spvSMod(_2790, _3804), _2790 / _3804)), 0) * 255.0) + float4(0.5));
                            int _3769 = _17982 + 13;
                            int2 _3850 = int2(_73.get_width(), _73.get_height());
                            int _3851 = _3850.x;
                            uint4 _3865 = uint4((_73.read(uint2(int2(spvSMod(_3769, _3851), _3769 / _3851)), 0) * 255.0) + float4(0.5));
                            int _3755 = _17982 + 14;
                            int2 _3907 = int2(_73.get_width(), _73.get_height());
                            int _3908 = _3907.x;
                            uint4 _3922 = uint4((_73.read(uint2(int2(spvSMod(_3755, _3908), _3755 / _3908)), 0) * 255.0) + float4(0.5));
                            int _3873 = _17982 + 15;
                            int2 _3954 = int2(_73.get_width(), _73.get_height());
                            int _3955 = _3954.x;
                            uint4 _3969 = uint4((_73.read(uint2(int2(spvSMod(_3873, _3955), _3873 / _3955)), 0) * 255.0) + float4(0.5));
                            bool _17986;
                            do
                            {
                                bool _3986 = any(_2868 < _3539.xy);
                                bool _3995;
                                if (!_3986)
                                {
                                    _3995 = any(_2868 >= _3539.zw);
                                }
                                else
                                {
                                    _3995 = _3986;
                                }
                                if (_3995)
                                {
                                    _17986 = false;
                                    break;
                                }
                                float2 _4003 = (_3539.zw - _3539.xy) * 0.5;
                                float2 _4009 = _2868 - (_3539.xy + _4003);
                                float _17985;
                                if (_4009.y < 0.0)
                                {
                                    _17985 = (_4009.x < 0.0) ? as_type<float>(((_3818.x | (_3818.y << 8u)) | (_3818.z << 16u)) | (_3818.w << 24u)) : as_type<float>(((_3865.x | (_3865.y << 8u)) | (_3865.z << 16u)) | (_3865.w << 24u));
                                }
                                else
                                {
                                    _17985 = (_4009.x < 0.0) ? as_type<float>(((_3969.x | (_3969.y << 8u)) | (_3969.z << 16u)) | (_3969.w << 24u)) : as_type<float>(((_3922.x | (_3922.y << 8u)) | (_3922.z << 16u)) | (_3922.w << 24u));
                                }
                                float2 _4047 = fast::max((abs(_4009) - _4003) + float2(_17985), float2(0.0));
                                _17986 = dot(_4047, _4047) <= (_17985 * _17985);
                                break;
                            } while(false);
                            if (!_17986)
                            {
                                _18009 = false;
                                _17998 = true;
                                break;
                            }
                        }
                        int2 _4082 = int2(_73.get_width(), _73.get_height());
                        int _4083 = _4082.x;
                        uint4 _4097 = uint4((_73.read(uint2(int2(spvSMod(_17982, _4083), _17982 / _4083)), 0) * 255.0) + float4(0.5));
                        _17982 = int(((_4097.x | (_4097.y << 8u)) | (_4097.z << 16u)) | (_4097.w << 24u));
                        continue;
                    }
                    else
                    {
                        _18009 = _17763;
                        _17998 = false;
                        break;
                    }
                }
                if (_17998)
                {
                    _18008 = _18009;
                    break;
                }
                _18008 = true;
                break;
            } while(false);
            if (_18008)
            {
                int2 _4153 = int2(_73.get_width(), _73.get_height());
                int _4154 = _4153.x;
                uint4 _4168 = uint4((_73.read(uint2(int2(spvSMod(_972, _4154), _972 / _4154)), 0) * 255.0) + float4(0.5));
                int _4119 = in.m_463 + 11;
                int2 _4200 = int2(_73.get_width(), _73.get_height());
                int _4201 = _4200.x;
                uint4 _4215 = uint4((_73.read(uint2(int2(spvSMod(_4119, _4201), _4119 / _4201)), 0) * 255.0) + float4(0.5));
                int _4105 = in.m_463 + 12;
                int2 _4257 = int2(_73.get_width(), _73.get_height());
                int _4258 = _4257.x;
                uint4 _4272 = uint4((_73.read(uint2(int2(spvSMod(_4105, _4258), _4105 / _4258)), 0) * 255.0) + float4(0.5));
                int _4223 = in.m_463 + 13;
                int2 _4304 = int2(_73.get_width(), _73.get_height());
                int _4305 = _4304.x;
                uint4 _4319 = uint4((_73.read(uint2(int2(spvSMod(_4223, _4305), _4223 / _4305)), 0) * 255.0) + float4(0.5));
                float4 _4111 = float4(as_type<float>(((_4168.x | (_4168.y << 8u)) | (_4168.z << 16u)) | (_4168.w << 24u)), as_type<float>(((_4215.x | (_4215.y << 8u)) | (_4215.z << 16u)) | (_4215.w << 24u)), as_type<float>(((_4272.x | (_4272.y << 8u)) | (_4272.z << 16u)) | (_4272.w << 24u)), as_type<float>(((_4319.x | (_4319.y << 8u)) | (_4319.z << 16u)) | (_4319.w << 24u)));
                int _995 = in.m_463 + 14;
                int2 _4375 = int2(_73.get_width(), _73.get_height());
                int _4376 = _4375.x;
                uint4 _4390 = uint4((_73.read(uint2(int2(spvSMod(_995, _4376), _995 / _4376)), 0) * 255.0) + float4(0.5));
                float _4349 = as_type<float>(((_4390.x | (_4390.y << 8u)) | (_4390.z << 16u)) | (_4390.w << 24u));
                int _4341 = in.m_463 + 15;
                int2 _4422 = int2(_73.get_width(), _73.get_height());
                int _4423 = _4422.x;
                uint4 _4437 = uint4((_73.read(uint2(int2(spvSMod(_4341, _4423), _4341 / _4423)), 0) * 255.0) + float4(0.5));
                float _4396 = as_type<float>(((_4437.x | (_4437.y << 8u)) | (_4437.z << 16u)) | (_4437.w << 24u));
                int _4327 = in.m_463 + 16;
                int2 _4479 = int2(_73.get_width(), _73.get_height());
                int _4480 = _4479.x;
                uint4 _4494 = uint4((_73.read(uint2(int2(spvSMod(_4327, _4480), _4327 / _4480)), 0) * 255.0) + float4(0.5));
                float _4453 = as_type<float>(((_4494.x | (_4494.y << 8u)) | (_4494.z << 16u)) | (_4494.w << 24u));
                int _4445 = in.m_463 + 17;
                int2 _4526 = int2(_73.get_width(), _73.get_height());
                int _4527 = _4526.x;
                uint4 _4541 = uint4((_73.read(uint2(int2(spvSMod(_4445, _4527), _4445 / _4527)), 0) * 255.0) + float4(0.5));
                float _4500 = as_type<float>(((_4541.x | (_4541.y << 8u)) | (_4541.z << 16u)) | (_4541.w << 24u));
                int _1000 = in.m_463 + 18;
                int2 _4573 = int2(_73.get_width(), _73.get_height());
                int _4574 = _4573.x;
                uint4 _4588 = uint4((_73.read(uint2(int2(spvSMod(_1000, _4574), _1000 / _4574)), 0) * 255.0) + float4(0.5));
                float _4547 = as_type<float>(((_4588.x | (_4588.y << 8u)) | (_4588.z << 16u)) | (_4588.w << 24u));
                if (_4547 > 0.0)
                {
                    float2 _4603 = (_4111.zw - _4111.xy) * 0.5;
                    float2 _4609 = _2344 - (_4111.xy + _4603);
                    float _18023;
                    if (_4609.y < 0.0)
                    {
                        _18023 = (_4609.x < 0.0) ? _4349 : _4396;
                    }
                    else
                    {
                        _18023 = (_4609.x < 0.0) ? _4500 : _4453;
                    }
                    float2 _4645 = (abs(_4609) - _4603) + float2(_18023);
                    float _4658 = (length(fast::max(_4645, float2(0.0))) + fast::min(fast::max(_4645.x, _4645.y), 0.0)) - _18023;
                    float _1019 = -_4547;
                    float4 _1023 = _4111 + float4(_4547, _4547, _1019, _1019);
                    float4 _1029 = fast::max(float4(_4349, _4396, _4453, _4500) - float4(_4547), float4(0.0));
                    float2 _4671 = _1023.xy;
                    float2 _4673 = (_1023.zw - _4671) * 0.5;
                    float2 _4679 = _2344 - (_4671 + _4673);
                    float _18026;
                    if (_4679.y < 0.0)
                    {
                        float _18025;
                        if (_4679.x < 0.0)
                        {
                            _18025 = _1029.x;
                        }
                        else
                        {
                            _18025 = _1029.y;
                        }
                        _18026 = _18025;
                    }
                    else
                    {
                        float _18024;
                        if (_4679.x < 0.0)
                        {
                            _18024 = _1029.w;
                        }
                        else
                        {
                            _18024 = _1029.z;
                        }
                        _18026 = _18024;
                    }
                    float2 _4715 = (abs(_4679) - _4673) + float2(_18026);
                    float _1037 = fwidth(_4658);
                    float _1039 = fast::max(_1037, 9.9999997473787516355514526367188e-05);
                    float _1052 = fast::clamp(0.5 - (_4658 / _1039), 0.0, 1.0) * (1.0 - fast::clamp(0.5 - (((length(fast::max(_4715, float2(0.0))) + fast::min(fast::max(_4715.x, _4715.y), 0.0)) - _18026) / _1039), 0.0, 1.0));
                    if (_1052 > 0.0)
                    {
                        int _1059 = in.m_463 + 2;
                        int2 _4754 = int2(_73.get_width(), _73.get_height());
                        int _4755 = _4754.x;
                        uint4 _4769 = uint4((_73.read(uint2(int2(spvSMod(_1059, _4755), _1059 / _4755)), 0) * 255.0) + float4(0.5));
                        int _1062 = int(((_4769.x | (_4769.y << 8u)) | (_4769.z << 16u)) | (_4769.w << 24u));
                        float4 _18038;
                        do
                        {
                            int2 _4971 = int2(_73.get_width(), _73.get_height());
                            int _4972 = _4971.x;
                            uint4 _4986 = uint4((_73.read(uint2(int2(spvSMod(_1062, _4972), _1062 / _4972)), 0) * 255.0) + float4(0.5));
                            int _4801 = int(((_4986.x | (_4986.y << 8u)) | (_4986.z << 16u)) | (_4986.w << 24u));
                            if (_4801 == 0)
                            {
                                int _4806 = _1062 + 1;
                                int2 _5000 = int2(_73.get_width(), _73.get_height());
                                int _5001 = _5000.x;
                                _18038 = float4(uint4((_73.read(uint2(int2(spvSMod(_4806, _5001), _4806 / _5001)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                                break;
                            }
                            int _4811 = _1062 + 1;
                            int2 _5057 = int2(_73.get_width(), _73.get_height());
                            int _5058 = _5057.x;
                            uint4 _5072 = uint4((_73.read(uint2(int2(spvSMod(_4811, _5058), _4811 / _5058)), 0) * 255.0) + float4(0.5));
                            int _5023 = _1062 + 2;
                            int2 _5104 = int2(_73.get_width(), _73.get_height());
                            int _5105 = _5104.x;
                            uint4 _5119 = uint4((_73.read(uint2(int2(spvSMod(_5023, _5105), _5023 / _5105)), 0) * 255.0) + float4(0.5));
                            float2 _4813 = in.m_292 - float2(as_type<float>(((_5072.x | (_5072.y << 8u)) | (_5072.z << 16u)) | (_5072.w << 24u)), as_type<float>(((_5119.x | (_5119.y << 8u)) | (_5119.z << 16u)) | (_5119.w << 24u)));
                            int _4815 = _1062 + 3;
                            int2 _5161 = int2(_73.get_width(), _73.get_height());
                            int _5162 = _5161.x;
                            uint4 _5176 = uint4((_73.read(uint2(int2(spvSMod(_4815, _5162), _4815 / _5162)), 0) * 255.0) + float4(0.5));
                            float _5135 = as_type<float>(((_5176.x | (_5176.y << 8u)) | (_5176.z << 16u)) | (_5176.w << 24u));
                            int _5127 = _1062 + 4;
                            int2 _5208 = int2(_73.get_width(), _73.get_height());
                            int _5209 = _5208.x;
                            uint4 _5223 = uint4((_73.read(uint2(int2(spvSMod(_5127, _5209), _5127 / _5209)), 0) * 255.0) + float4(0.5));
                            float _18027;
                            if (_4801 == 1)
                            {
                                _18027 = dot(_4813, float2(_5135, as_type<float>(((_5223.x | (_5223.y << 8u)) | (_5223.z << 16u)) | (_5223.w << 24u))));
                            }
                            else
                            {
                                float _18028;
                                if (_4801 == 2)
                                {
                                    _18028 = length(_4813) * _5135;
                                }
                                else
                                {
                                    _18028 = fract(((precise::atan2(_4813.y, _4813.x) * 0.15915493667125701904296875) + 0.5) - _5135);
                                }
                                _18027 = _18028;
                            }
                            int _4847 = _1062 + 5;
                            int2 _5249 = int2(_73.get_width(), _73.get_height());
                            int _5250 = _5249.x;
                            uint4 _5264 = uint4((_73.read(uint2(int2(spvSMod(_4847, _5250), _4847 / _5250)), 0) * 255.0) + float4(0.5));
                            int _4849 = int(((_5264.x | (_5264.y << 8u)) | (_5264.z << 16u)) | (_5264.w << 24u));
                            float _18029;
                            if (_4849 == 1)
                            {
                                _18029 = fract(_18027);
                            }
                            else
                            {
                                _18029 = _18027;
                            }
                            float _18030;
                            if (_4849 == 2)
                            {
                                _18030 = 1.0 - abs(mod(_18029, 2.0) - 1.0);
                            }
                            else
                            {
                                _18030 = _18029;
                            }
                            int _4866 = _1062 + 6;
                            int2 _5290 = int2(_73.get_width(), _73.get_height());
                            int _5291 = _5290.x;
                            uint4 _5305 = uint4((_73.read(uint2(int2(spvSMod(_4866, _5291), _4866 / _5291)), 0) * 255.0) + float4(0.5));
                            int _4868 = int(((_5305.x | (_5305.y << 8u)) | (_5305.z << 16u)) | (_5305.w << 24u));
                            int _4870 = _1062 + 7;
                            if (_4868 == 0)
                            {
                                _18038 = float4(0.0);
                                break;
                            }
                            if ((_4868 == 1) || (_18030 <= 0.0))
                            {
                                int _4882 = _1062 + 8;
                                int2 _5319 = int2(_73.get_width(), _73.get_height());
                                int _5320 = _5319.x;
                                _18038 = float4(uint4((_73.read(uint2(int2(spvSMod(_4882, _5320), _4882 / _5320)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                                break;
                            }
                            if (_18030 >= 1.0)
                            {
                                int _4892 = (_4870 + (2 * _4868)) - 1;
                                int2 _5348 = int2(_73.get_width(), _73.get_height());
                                int _5349 = _5348.x;
                                _18038 = float4(uint4((_73.read(uint2(int2(spvSMod(_4892, _5349), _4892 / _5349)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                                break;
                            }
                            int _18033;
                            _18033 = _4870;
                            int _18031 = 1;
                            for (;;)
                            {
                                bool _4900 = _18031 < (_4868 - 1);
                                bool _4908;
                                if (_4900)
                                {
                                    int _4904 = _18033 + 2;
                                    int2 _5395 = int2(_73.get_width(), _73.get_height());
                                    int _5396 = _5395.x;
                                    uint4 _5410 = uint4((_73.read(uint2(int2(spvSMod(_4904, _5396), _4904 / _5396)), 0) * 255.0) + float4(0.5));
                                    _4908 = _18030 > as_type<float>(((_5410.x | (_5410.y << 8u)) | (_5410.z << 16u)) | (_5410.w << 24u));
                                }
                                else
                                {
                                    _4908 = _4900;
                                }
                                if (_4908)
                                {
                                    _18033 += 2;
                                    _18031++;
                                    continue;
                                }
                                else
                                {
                                    break;
                                }
                            }
                            int2 _5442 = int2(_73.get_width(), _73.get_height());
                            int _5443 = _5442.x;
                            uint4 _5457 = uint4((_73.read(uint2(int2(spvSMod(_18033, _5443), _18033 / _5443)), 0) * 255.0) + float4(0.5));
                            float _5416 = as_type<float>(((_5457.x | (_5457.y << 8u)) | (_5457.z << 16u)) | (_5457.w << 24u));
                            int _4919 = _18033 + 2;
                            int2 _5489 = int2(_73.get_width(), _73.get_height());
                            int _5490 = _5489.x;
                            uint4 _5504 = uint4((_73.read(uint2(int2(spvSMod(_4919, _5490), _4919 / _5490)), 0) * 255.0) + float4(0.5));
                            float _5463 = as_type<float>(((_5504.x | (_5504.y << 8u)) | (_5504.z << 16u)) | (_5504.w << 24u));
                            int _4922 = _18033 + 1;
                            int2 _5518 = int2(_73.get_width(), _73.get_height());
                            int _5519 = _5518.x;
                            int _4925 = _18033 + 3;
                            int2 _5547 = int2(_73.get_width(), _73.get_height());
                            int _5548 = _5547.x;
                            float _18036;
                            if (_5463 > _5416)
                            {
                                _18036 = fast::clamp((_18030 - _5416) / (_5463 - _5416), 0.0, 1.0);
                            }
                            else
                            {
                                _18036 = 0.0;
                            }
                            _18038 = mix(float4(uint4((_73.read(uint2(int2(spvSMod(_4922, _5519), _4922 / _5519)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_73.read(uint2(int2(spvSMod(_4925, _5548), _4925 / _5548)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_18036));
                            break;
                        } while(false);
                        int _1071 = in.m_463 + 3;
                        int2 _5594 = int2(_73.get_width(), _73.get_height());
                        int _5595 = _5594.x;
                        uint4 _5609 = uint4((_73.read(uint2(int2(spvSMod(_1071, _5595), _1071 / _5595)), 0) * 255.0) + float4(0.5));
                        out.m_966 = float4(_18038.xyz, (_18038.w * as_type<float>(((_5609.x | (_5609.y << 8u)) | (_5609.z << 16u)) | (_5609.w << 24u))) * _1052);
                        break;
                    }
                }
            }
            discard_fragment();
        }
        if (_879 || (_877 == 1))
        {
            int _1092 = in.m_463 + 4;
            int2 _5672 = int2(_73.get_width(), _73.get_height());
            int _5673 = _5672.x;
            uint4 _5687 = uint4((_73.read(uint2(int2(spvSMod(_1092, _5673), _1092 / _5673)), 0) * 255.0) + float4(0.5));
            int _5638 = in.m_463 + 5;
            int2 _5719 = int2(_73.get_width(), _73.get_height());
            int _5720 = _5719.x;
            uint4 _5734 = uint4((_73.read(uint2(int2(spvSMod(_5638, _5720), _5638 / _5720)), 0) * 255.0) + float4(0.5));
            int _5621 = in.m_463 + 6;
            int2 _5776 = int2(_73.get_width(), _73.get_height());
            int _5777 = _5776.x;
            uint4 _5791 = uint4((_73.read(uint2(int2(spvSMod(_5621, _5777), _5621 / _5777)), 0) * 255.0) + float4(0.5));
            int _5742 = in.m_463 + 7;
            int2 _5823 = int2(_73.get_width(), _73.get_height());
            int _5824 = _5823.x;
            uint4 _5838 = uint4((_73.read(uint2(int2(spvSMod(_5742, _5824), _5742 / _5824)), 0) * 255.0) + float4(0.5));
            int _5628 = in.m_463 + 8;
            int2 _5880 = int2(_73.get_width(), _73.get_height());
            int _5881 = _5880.x;
            uint4 _5895 = uint4((_73.read(uint2(int2(spvSMod(_5628, _5881), _5628 / _5881)), 0) * 255.0) + float4(0.5));
            int _5846 = in.m_463 + 9;
            int2 _5927 = int2(_73.get_width(), _73.get_height());
            int _5928 = _5927.x;
            uint4 _5942 = uint4((_73.read(uint2(int2(spvSMod(_5846, _5928), _5846 / _5928)), 0) * 255.0) + float4(0.5));
            float2 _5630 = ((float2(as_type<float>(((_5687.x | (_5687.y << 8u)) | (_5687.z << 16u)) | (_5687.w << 24u)), as_type<float>(((_5734.x | (_5734.y << 8u)) | (_5734.z << 16u)) | (_5734.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_5791.x | (_5791.y << 8u)) | (_5791.z << 16u)) | (_5791.w << 24u)), as_type<float>(((_5838.x | (_5838.y << 8u)) | (_5838.z << 16u)) | (_5838.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_5895.x | (_5895.y << 8u)) | (_5895.z << 16u)) | (_5895.w << 24u)), as_type<float>(((_5942.x | (_5942.y << 8u)) | (_5942.z << 16u)) | (_5942.w << 24u)));
            int2 _5998 = int2(_73.get_width(), _73.get_height());
            int _5999 = _5998.x;
            uint4 _6013 = uint4((_73.read(uint2(int2(spvSMod(_972, _5999), _972 / _5999)), 0) * 255.0) + float4(0.5));
            int _5964 = in.m_463 + 11;
            int2 _6045 = int2(_73.get_width(), _73.get_height());
            int _6046 = _6045.x;
            uint4 _6060 = uint4((_73.read(uint2(int2(spvSMod(_5964, _6046), _5964 / _6046)), 0) * 255.0) + float4(0.5));
            int _5950 = in.m_463 + 12;
            int2 _6102 = int2(_73.get_width(), _73.get_height());
            int _6103 = _6102.x;
            uint4 _6117 = uint4((_73.read(uint2(int2(spvSMod(_5950, _6103), _5950 / _6103)), 0) * 255.0) + float4(0.5));
            int _6068 = in.m_463 + 13;
            int2 _6149 = int2(_73.get_width(), _73.get_height());
            int _6150 = _6149.x;
            uint4 _6164 = uint4((_73.read(uint2(int2(spvSMod(_6068, _6150), _6068 / _6150)), 0) * 255.0) + float4(0.5));
            float4 _5956 = float4(as_type<float>(((_6013.x | (_6013.y << 8u)) | (_6013.z << 16u)) | (_6013.w << 24u)), as_type<float>(((_6060.x | (_6060.y << 8u)) | (_6060.z << 16u)) | (_6060.w << 24u)), as_type<float>(((_6117.x | (_6117.y << 8u)) | (_6117.z << 16u)) | (_6117.w << 24u)), as_type<float>(((_6164.x | (_6164.y << 8u)) | (_6164.z << 16u)) | (_6164.w << 24u)));
            float _17903;
            if (_879)
            {
                float2 _1109 = fast::max(fwidth(_5630), float2(9.9999997473787516355514526367188e-05));
                float2 _1119 = fast::min(_5630 - _5956.xy, _5956.zw - _5630);
                _17903 = fast::clamp((_1119.x / _1109.x) + 0.5, 0.0, 1.0) * fast::clamp((_1119.y / _1109.y) + 0.5, 0.0, 1.0);
            }
            else
            {
                int _1139 = in.m_463 + 14;
                int2 _6220 = int2(_73.get_width(), _73.get_height());
                int _6221 = _6220.x;
                uint4 _6235 = uint4((_73.read(uint2(int2(spvSMod(_1139, _6221), _1139 / _6221)), 0) * 255.0) + float4(0.5));
                int _6186 = in.m_463 + 15;
                int2 _6267 = int2(_73.get_width(), _73.get_height());
                int _6268 = _6267.x;
                uint4 _6282 = uint4((_73.read(uint2(int2(spvSMod(_6186, _6268), _6186 / _6268)), 0) * 255.0) + float4(0.5));
                int _6172 = in.m_463 + 16;
                int2 _6324 = int2(_73.get_width(), _73.get_height());
                int _6325 = _6324.x;
                uint4 _6339 = uint4((_73.read(uint2(int2(spvSMod(_6172, _6325), _6172 / _6325)), 0) * 255.0) + float4(0.5));
                int _6290 = in.m_463 + 17;
                int2 _6371 = int2(_73.get_width(), _73.get_height());
                int _6372 = _6371.x;
                uint4 _6386 = uint4((_73.read(uint2(int2(spvSMod(_6290, _6372), _6290 / _6372)), 0) * 255.0) + float4(0.5));
                float2 _6401 = (_5956.zw - _5956.xy) * 0.5;
                float2 _6407 = _5630 - (_5956.xy + _6401);
                float _17902;
                if (_6407.y < 0.0)
                {
                    _17902 = (_6407.x < 0.0) ? as_type<float>(((_6235.x | (_6235.y << 8u)) | (_6235.z << 16u)) | (_6235.w << 24u)) : as_type<float>(((_6282.x | (_6282.y << 8u)) | (_6282.z << 16u)) | (_6282.w << 24u));
                }
                else
                {
                    _17902 = (_6407.x < 0.0) ? as_type<float>(((_6386.x | (_6386.y << 8u)) | (_6386.z << 16u)) | (_6386.w << 24u)) : as_type<float>(((_6339.x | (_6339.y << 8u)) | (_6339.z << 16u)) | (_6339.w << 24u));
                }
                float2 _6443 = (abs(_6407) - _6401) + float2(_17902);
                float _6456 = (length(fast::max(_6443, float2(0.0))) + fast::min(fast::max(_6443.x, _6443.y), 0.0)) - _17902;
                _17903 = fast::clamp(0.5 - (_6456 / fast::max(fwidth(_6456), 9.9999997473787516355514526367188e-05)), 0.0, 1.0);
            }
            bool _1156 = _17903 <= 0.0;
            bool _1164;
            if (!_1156)
            {
                bool _17930;
                do
                {
                    int _6483 = in.m_463 + 1;
                    int2 _6632 = int2(_73.get_width(), _73.get_height());
                    int _6633 = _6632.x;
                    uint4 _6647 = uint4((_73.read(uint2(int2(spvSMod(_6483, _6633), _6483 / _6633)), 0) * 255.0) + float4(0.5));
                    int _6485 = int(((_6647.x | (_6647.y << 8u)) | (_6647.z << 16u)) | (_6647.w << 24u));
                    bool _17920;
                    bool _17931;
                    int _17904 = _6485;
                    for (;;)
                    {
                        if (_17904 != 0)
                        {
                            int _6492 = _17904 + 2;
                            int2 _6710 = int2(_73.get_width(), _73.get_height());
                            int _6711 = _6710.x;
                            uint4 _6725 = uint4((_73.read(uint2(int2(spvSMod(_6492, _6711), _6492 / _6711)), 0) * 255.0) + float4(0.5));
                            int _6676 = _17904 + 3;
                            int2 _6757 = int2(_73.get_width(), _73.get_height());
                            int _6758 = _6757.x;
                            uint4 _6772 = uint4((_73.read(uint2(int2(spvSMod(_6676, _6758), _6676 / _6758)), 0) * 255.0) + float4(0.5));
                            int _6659 = _17904 + 4;
                            int2 _6814 = int2(_73.get_width(), _73.get_height());
                            int _6815 = _6814.x;
                            uint4 _6829 = uint4((_73.read(uint2(int2(spvSMod(_6659, _6815), _6659 / _6815)), 0) * 255.0) + float4(0.5));
                            int _6780 = _17904 + 5;
                            int2 _6861 = int2(_73.get_width(), _73.get_height());
                            int _6862 = _6861.x;
                            uint4 _6876 = uint4((_73.read(uint2(int2(spvSMod(_6780, _6862), _6780 / _6862)), 0) * 255.0) + float4(0.5));
                            int _6666 = _17904 + 6;
                            int2 _6918 = int2(_73.get_width(), _73.get_height());
                            int _6919 = _6918.x;
                            uint4 _6933 = uint4((_73.read(uint2(int2(spvSMod(_6666, _6919), _6666 / _6919)), 0) * 255.0) + float4(0.5));
                            int _6884 = _17904 + 7;
                            int2 _6965 = int2(_73.get_width(), _73.get_height());
                            int _6966 = _6965.x;
                            uint4 _6980 = uint4((_73.read(uint2(int2(spvSMod(_6884, _6966), _6884 / _6966)), 0) * 255.0) + float4(0.5));
                            float2 _6668 = ((float2(as_type<float>(((_6725.x | (_6725.y << 8u)) | (_6725.z << 16u)) | (_6725.w << 24u)), as_type<float>(((_6772.x | (_6772.y << 8u)) | (_6772.z << 16u)) | (_6772.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_6829.x | (_6829.y << 8u)) | (_6829.z << 16u)) | (_6829.w << 24u)), as_type<float>(((_6876.x | (_6876.y << 8u)) | (_6876.z << 16u)) | (_6876.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_6933.x | (_6933.y << 8u)) | (_6933.z << 16u)) | (_6933.w << 24u)), as_type<float>(((_6980.x | (_6980.y << 8u)) | (_6980.z << 16u)) | (_6980.w << 24u)));
                            int _6496 = _17904 + 1;
                            int2 _7006 = int2(_73.get_width(), _73.get_height());
                            int _7007 = _7006.x;
                            uint4 _7021 = uint4((_73.read(uint2(int2(spvSMod(_6496, _7007), _6496 / _7007)), 0) * 255.0) + float4(0.5));
                            if (int(((_7021.x | (_7021.y << 8u)) | (_7021.z << 16u)) | (_7021.w << 24u)) == 1)
                            {
                                int _6502 = _17904 + 9;
                                int2 _7047 = int2(_73.get_width(), _73.get_height());
                                int _7048 = _7047.x;
                                uint4 _7062 = uint4((_73.read(uint2(int2(spvSMod(_6502, _7048), _6502 / _7048)), 0) * 255.0) + float4(0.5));
                                int _6504 = int(((_7062.x | (_7062.y << 8u)) | (_7062.z << 16u)) | (_7062.w << 24u));
                                int _6506 = _17904 + 10;
                                int _17911;
                                _17911 = 0;
                                int _18081;
                                for (int _17909 = _6506; _17909 < (_6506 + (_6504 * 4)); _17911 = _18081, _17909 += 4)
                                {
                                    int2 _7118 = int2(_73.get_width(), _73.get_height());
                                    int _7119 = _7118.x;
                                    uint4 _7133 = uint4((_73.read(uint2(int2(spvSMod(_17909, _7119), _17909 / _7119)), 0) * 255.0) + float4(0.5));
                                    float _7092 = as_type<float>(((_7133.x | (_7133.y << 8u)) | (_7133.z << 16u)) | (_7133.w << 24u));
                                    int _7084 = _17909 + 1;
                                    int2 _7165 = int2(_73.get_width(), _73.get_height());
                                    int _7166 = _7165.x;
                                    uint4 _7180 = uint4((_73.read(uint2(int2(spvSMod(_7084, _7166), _7084 / _7166)), 0) * 255.0) + float4(0.5));
                                    float _7139 = as_type<float>(((_7180.x | (_7180.y << 8u)) | (_7180.z << 16u)) | (_7180.w << 24u));
                                    int _7070 = _17909 + 2;
                                    int2 _7222 = int2(_73.get_width(), _73.get_height());
                                    int _7223 = _7222.x;
                                    uint4 _7237 = uint4((_73.read(uint2(int2(spvSMod(_7070, _7223), _7070 / _7223)), 0) * 255.0) + float4(0.5));
                                    int _7188 = _17909 + 3;
                                    int2 _7269 = int2(_73.get_width(), _73.get_height());
                                    int _7270 = _7269.x;
                                    uint4 _7284 = uint4((_73.read(uint2(int2(spvSMod(_7188, _7270), _7188 / _7270)), 0) * 255.0) + float4(0.5));
                                    float _7243 = as_type<float>(((_7284.x | (_7284.y << 8u)) | (_7284.z << 16u)) | (_7284.w << 24u));
                                    bool _6529 = (_7139 <= _6668.y) != (_7243 <= _6668.y);
                                    bool _6555;
                                    if (_6529)
                                    {
                                        _6555 = (_7092 + (((_6668.y - _7139) * (as_type<float>(((_7237.x | (_7237.y << 8u)) | (_7237.z << 16u)) | (_7237.w << 24u)) - _7092)) / (_7243 - _7139))) > _6668.x;
                                    }
                                    else
                                    {
                                        _6555 = _6529;
                                    }
                                    if (_6555)
                                    {
                                        _18081 = _17911 + ((_7243 > _7139) ? 1 : (-1));
                                    }
                                    else
                                    {
                                        _18081 = _17911;
                                    }
                                }
                                int _6571 = _17904 + 8;
                                int2 _7310 = int2(_73.get_width(), _73.get_height());
                                int _7311 = _7310.x;
                                uint4 _7325 = uint4((_73.read(uint2(int2(spvSMod(_6571, _7311), _6571 / _7311)), 0) * 255.0) + float4(0.5));
                                bool _17912;
                                if ((((_7325.x | (_7325.y << 8u)) | (_7325.z << 16u)) | (_7325.w << 24u)) == 0u)
                                {
                                    _17912 = _17911 == 0;
                                }
                                else
                                {
                                    _17912 = (_17911 & 1) == 0;
                                }
                                if (_17912)
                                {
                                    _17931 = false;
                                    _17920 = true;
                                    break;
                                }
                            }
                            else
                            {
                                int _6587 = _17904 + 8;
                                int2 _7381 = int2(_73.get_width(), _73.get_height());
                                int _7382 = _7381.x;
                                uint4 _7396 = uint4((_73.read(uint2(int2(spvSMod(_6587, _7382), _6587 / _7382)), 0) * 255.0) + float4(0.5));
                                int _7347 = _17904 + 9;
                                int2 _7428 = int2(_73.get_width(), _73.get_height());
                                int _7429 = _7428.x;
                                uint4 _7443 = uint4((_73.read(uint2(int2(spvSMod(_7347, _7429), _7347 / _7429)), 0) * 255.0) + float4(0.5));
                                int _7333 = _17904 + 10;
                                int2 _7485 = int2(_73.get_width(), _73.get_height());
                                int _7486 = _7485.x;
                                uint4 _7500 = uint4((_73.read(uint2(int2(spvSMod(_7333, _7486), _7333 / _7486)), 0) * 255.0) + float4(0.5));
                                int _7451 = _17904 + 11;
                                int2 _7532 = int2(_73.get_width(), _73.get_height());
                                int _7533 = _7532.x;
                                uint4 _7547 = uint4((_73.read(uint2(int2(spvSMod(_7451, _7533), _7451 / _7533)), 0) * 255.0) + float4(0.5));
                                float4 _7339 = float4(as_type<float>(((_7396.x | (_7396.y << 8u)) | (_7396.z << 16u)) | (_7396.w << 24u)), as_type<float>(((_7443.x | (_7443.y << 8u)) | (_7443.z << 16u)) | (_7443.w << 24u)), as_type<float>(((_7500.x | (_7500.y << 8u)) | (_7500.z << 16u)) | (_7500.w << 24u)), as_type<float>(((_7547.x | (_7547.y << 8u)) | (_7547.z << 16u)) | (_7547.w << 24u)));
                                int _6590 = _17904 + 12;
                                int2 _7603 = int2(_73.get_width(), _73.get_height());
                                int _7604 = _7603.x;
                                uint4 _7618 = uint4((_73.read(uint2(int2(spvSMod(_6590, _7604), _6590 / _7604)), 0) * 255.0) + float4(0.5));
                                int _7569 = _17904 + 13;
                                int2 _7650 = int2(_73.get_width(), _73.get_height());
                                int _7651 = _7650.x;
                                uint4 _7665 = uint4((_73.read(uint2(int2(spvSMod(_7569, _7651), _7569 / _7651)), 0) * 255.0) + float4(0.5));
                                int _7555 = _17904 + 14;
                                int2 _7707 = int2(_73.get_width(), _73.get_height());
                                int _7708 = _7707.x;
                                uint4 _7722 = uint4((_73.read(uint2(int2(spvSMod(_7555, _7708), _7555 / _7708)), 0) * 255.0) + float4(0.5));
                                int _7673 = _17904 + 15;
                                int2 _7754 = int2(_73.get_width(), _73.get_height());
                                int _7755 = _7754.x;
                                uint4 _7769 = uint4((_73.read(uint2(int2(spvSMod(_7673, _7755), _7673 / _7755)), 0) * 255.0) + float4(0.5));
                                bool _17908;
                                do
                                {
                                    bool _7786 = any(_6668 < _7339.xy);
                                    bool _7795;
                                    if (!_7786)
                                    {
                                        _7795 = any(_6668 >= _7339.zw);
                                    }
                                    else
                                    {
                                        _7795 = _7786;
                                    }
                                    if (_7795)
                                    {
                                        _17908 = false;
                                        break;
                                    }
                                    float2 _7803 = (_7339.zw - _7339.xy) * 0.5;
                                    float2 _7809 = _6668 - (_7339.xy + _7803);
                                    float _17907;
                                    if (_7809.y < 0.0)
                                    {
                                        _17907 = (_7809.x < 0.0) ? as_type<float>(((_7618.x | (_7618.y << 8u)) | (_7618.z << 16u)) | (_7618.w << 24u)) : as_type<float>(((_7665.x | (_7665.y << 8u)) | (_7665.z << 16u)) | (_7665.w << 24u));
                                    }
                                    else
                                    {
                                        _17907 = (_7809.x < 0.0) ? as_type<float>(((_7769.x | (_7769.y << 8u)) | (_7769.z << 16u)) | (_7769.w << 24u)) : as_type<float>(((_7722.x | (_7722.y << 8u)) | (_7722.z << 16u)) | (_7722.w << 24u));
                                    }
                                    float2 _7847 = fast::max((abs(_7809) - _7803) + float2(_17907), float2(0.0));
                                    _17908 = dot(_7847, _7847) <= (_17907 * _17907);
                                    break;
                                } while(false);
                                if (!_17908)
                                {
                                    _17931 = false;
                                    _17920 = true;
                                    break;
                                }
                            }
                            int2 _7882 = int2(_73.get_width(), _73.get_height());
                            int _7883 = _7882.x;
                            uint4 _7897 = uint4((_73.read(uint2(int2(spvSMod(_17904, _7883), _17904 / _7883)), 0) * 255.0) + float4(0.5));
                            _17904 = int(((_7897.x | (_7897.y << 8u)) | (_7897.z << 16u)) | (_7897.w << 24u));
                            continue;
                        }
                        else
                        {
                            _17931 = _17763;
                            _17920 = false;
                            break;
                        }
                    }
                    if (_17920)
                    {
                        _17930 = _17931;
                        break;
                    }
                    _17930 = true;
                    break;
                } while(false);
                _1164 = !_17930;
            }
            else
            {
                _1164 = _1156;
            }
            if (_1164)
            {
                discard_fragment();
            }
            int _1170 = in.m_463 + 2;
            int2 _7923 = int2(_73.get_width(), _73.get_height());
            int _7924 = _7923.x;
            uint4 _7938 = uint4((_73.read(uint2(int2(spvSMod(_1170, _7924), _1170 / _7924)), 0) * 255.0) + float4(0.5));
            int _1173 = int(((_7938.x | (_7938.y << 8u)) | (_7938.z << 16u)) | (_7938.w << 24u));
            float4 _17958;
            do
            {
                int2 _8140 = int2(_73.get_width(), _73.get_height());
                int _8141 = _8140.x;
                uint4 _8155 = uint4((_73.read(uint2(int2(spvSMod(_1173, _8141), _1173 / _8141)), 0) * 255.0) + float4(0.5));
                int _7970 = int(((_8155.x | (_8155.y << 8u)) | (_8155.z << 16u)) | (_8155.w << 24u));
                if (_7970 == 0)
                {
                    int _7975 = _1173 + 1;
                    int2 _8169 = int2(_73.get_width(), _73.get_height());
                    int _8170 = _8169.x;
                    _17958 = float4(uint4((_73.read(uint2(int2(spvSMod(_7975, _8170), _7975 / _8170)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _7980 = _1173 + 1;
                int2 _8226 = int2(_73.get_width(), _73.get_height());
                int _8227 = _8226.x;
                uint4 _8241 = uint4((_73.read(uint2(int2(spvSMod(_7980, _8227), _7980 / _8227)), 0) * 255.0) + float4(0.5));
                int _8192 = _1173 + 2;
                int2 _8273 = int2(_73.get_width(), _73.get_height());
                int _8274 = _8273.x;
                uint4 _8288 = uint4((_73.read(uint2(int2(spvSMod(_8192, _8274), _8192 / _8274)), 0) * 255.0) + float4(0.5));
                float2 _7982 = in.m_292 - float2(as_type<float>(((_8241.x | (_8241.y << 8u)) | (_8241.z << 16u)) | (_8241.w << 24u)), as_type<float>(((_8288.x | (_8288.y << 8u)) | (_8288.z << 16u)) | (_8288.w << 24u)));
                int _7984 = _1173 + 3;
                int2 _8330 = int2(_73.get_width(), _73.get_height());
                int _8331 = _8330.x;
                uint4 _8345 = uint4((_73.read(uint2(int2(spvSMod(_7984, _8331), _7984 / _8331)), 0) * 255.0) + float4(0.5));
                float _8304 = as_type<float>(((_8345.x | (_8345.y << 8u)) | (_8345.z << 16u)) | (_8345.w << 24u));
                int _8296 = _1173 + 4;
                int2 _8377 = int2(_73.get_width(), _73.get_height());
                int _8378 = _8377.x;
                uint4 _8392 = uint4((_73.read(uint2(int2(spvSMod(_8296, _8378), _8296 / _8378)), 0) * 255.0) + float4(0.5));
                float _17947;
                if (_7970 == 1)
                {
                    _17947 = dot(_7982, float2(_8304, as_type<float>(((_8392.x | (_8392.y << 8u)) | (_8392.z << 16u)) | (_8392.w << 24u))));
                }
                else
                {
                    float _17948;
                    if (_7970 == 2)
                    {
                        _17948 = length(_7982) * _8304;
                    }
                    else
                    {
                        _17948 = fract(((precise::atan2(_7982.y, _7982.x) * 0.15915493667125701904296875) + 0.5) - _8304);
                    }
                    _17947 = _17948;
                }
                int _8016 = _1173 + 5;
                int2 _8418 = int2(_73.get_width(), _73.get_height());
                int _8419 = _8418.x;
                uint4 _8433 = uint4((_73.read(uint2(int2(spvSMod(_8016, _8419), _8016 / _8419)), 0) * 255.0) + float4(0.5));
                int _8018 = int(((_8433.x | (_8433.y << 8u)) | (_8433.z << 16u)) | (_8433.w << 24u));
                float _17949;
                if (_8018 == 1)
                {
                    _17949 = fract(_17947);
                }
                else
                {
                    _17949 = _17947;
                }
                float _17950;
                if (_8018 == 2)
                {
                    _17950 = 1.0 - abs(mod(_17949, 2.0) - 1.0);
                }
                else
                {
                    _17950 = _17949;
                }
                int _8035 = _1173 + 6;
                int2 _8459 = int2(_73.get_width(), _73.get_height());
                int _8460 = _8459.x;
                uint4 _8474 = uint4((_73.read(uint2(int2(spvSMod(_8035, _8460), _8035 / _8460)), 0) * 255.0) + float4(0.5));
                int _8037 = int(((_8474.x | (_8474.y << 8u)) | (_8474.z << 16u)) | (_8474.w << 24u));
                int _8039 = _1173 + 7;
                if (_8037 == 0)
                {
                    _17958 = float4(0.0);
                    break;
                }
                if ((_8037 == 1) || (_17950 <= 0.0))
                {
                    int _8051 = _1173 + 8;
                    int2 _8488 = int2(_73.get_width(), _73.get_height());
                    int _8489 = _8488.x;
                    _17958 = float4(uint4((_73.read(uint2(int2(spvSMod(_8051, _8489), _8051 / _8489)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                if (_17950 >= 1.0)
                {
                    int _8061 = (_8039 + (2 * _8037)) - 1;
                    int2 _8517 = int2(_73.get_width(), _73.get_height());
                    int _8518 = _8517.x;
                    _17958 = float4(uint4((_73.read(uint2(int2(spvSMod(_8061, _8518), _8061 / _8518)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _17953;
                _17953 = _8039;
                int _17951 = 1;
                for (;;)
                {
                    bool _8069 = _17951 < (_8037 - 1);
                    bool _8077;
                    if (_8069)
                    {
                        int _8073 = _17953 + 2;
                        int2 _8564 = int2(_73.get_width(), _73.get_height());
                        int _8565 = _8564.x;
                        uint4 _8579 = uint4((_73.read(uint2(int2(spvSMod(_8073, _8565), _8073 / _8565)), 0) * 255.0) + float4(0.5));
                        _8077 = _17950 > as_type<float>(((_8579.x | (_8579.y << 8u)) | (_8579.z << 16u)) | (_8579.w << 24u));
                    }
                    else
                    {
                        _8077 = _8069;
                    }
                    if (_8077)
                    {
                        _17953 += 2;
                        _17951++;
                        continue;
                    }
                    else
                    {
                        break;
                    }
                }
                int2 _8611 = int2(_73.get_width(), _73.get_height());
                int _8612 = _8611.x;
                uint4 _8626 = uint4((_73.read(uint2(int2(spvSMod(_17953, _8612), _17953 / _8612)), 0) * 255.0) + float4(0.5));
                float _8585 = as_type<float>(((_8626.x | (_8626.y << 8u)) | (_8626.z << 16u)) | (_8626.w << 24u));
                int _8088 = _17953 + 2;
                int2 _8658 = int2(_73.get_width(), _73.get_height());
                int _8659 = _8658.x;
                uint4 _8673 = uint4((_73.read(uint2(int2(spvSMod(_8088, _8659), _8088 / _8659)), 0) * 255.0) + float4(0.5));
                float _8632 = as_type<float>(((_8673.x | (_8673.y << 8u)) | (_8673.z << 16u)) | (_8673.w << 24u));
                int _8091 = _17953 + 1;
                int2 _8687 = int2(_73.get_width(), _73.get_height());
                int _8688 = _8687.x;
                int _8094 = _17953 + 3;
                int2 _8716 = int2(_73.get_width(), _73.get_height());
                int _8717 = _8716.x;
                float _17956;
                if (_8632 > _8585)
                {
                    _17956 = fast::clamp((_17950 - _8585) / (_8632 - _8585), 0.0, 1.0);
                }
                else
                {
                    _17956 = 0.0;
                }
                _17958 = mix(float4(uint4((_73.read(uint2(int2(spvSMod(_8091, _8688), _8091 / _8688)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_73.read(uint2(int2(spvSMod(_8094, _8717), _8094 / _8717)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_17956));
                break;
            } while(false);
            int _1181 = in.m_463 + 3;
            int2 _8763 = int2(_73.get_width(), _73.get_height());
            int _8764 = _8763.x;
            uint4 _8778 = uint4((_73.read(uint2(int2(spvSMod(_1181, _8764), _1181 / _8764)), 0) * 255.0) + float4(0.5));
            out.m_966 = float4(_17958.xyz, (_17958.w * as_type<float>(((_8778.x | (_8778.y << 8u)) | (_8778.z << 16u)) | (_8778.w << 24u))) * _17903);
            break;
        }
        bool _1193 = _877 == 4;
        bool _1195 = _877 == 5;
        bool _1199 = (_1193 || _1195) || (_877 == 6);
        if (_1199)
        {
            int _1204 = in.m_463 + 4;
            int2 _8841 = int2(_73.get_width(), _73.get_height());
            int _8842 = _8841.x;
            uint4 _8856 = uint4((_73.read(uint2(int2(spvSMod(_1204, _8842), _1204 / _8842)), 0) * 255.0) + float4(0.5));
            int _8807 = in.m_463 + 5;
            int2 _8888 = int2(_73.get_width(), _73.get_height());
            int _8889 = _8888.x;
            uint4 _8903 = uint4((_73.read(uint2(int2(spvSMod(_8807, _8889), _8807 / _8889)), 0) * 255.0) + float4(0.5));
            int _8790 = in.m_463 + 6;
            int2 _8945 = int2(_73.get_width(), _73.get_height());
            int _8946 = _8945.x;
            uint4 _8960 = uint4((_73.read(uint2(int2(spvSMod(_8790, _8946), _8790 / _8946)), 0) * 255.0) + float4(0.5));
            int _8911 = in.m_463 + 7;
            int2 _8992 = int2(_73.get_width(), _73.get_height());
            int _8993 = _8992.x;
            uint4 _9007 = uint4((_73.read(uint2(int2(spvSMod(_8911, _8993), _8911 / _8993)), 0) * 255.0) + float4(0.5));
            int _8797 = in.m_463 + 8;
            int2 _9049 = int2(_73.get_width(), _73.get_height());
            int _9050 = _9049.x;
            uint4 _9064 = uint4((_73.read(uint2(int2(spvSMod(_8797, _9050), _8797 / _9050)), 0) * 255.0) + float4(0.5));
            int _9015 = in.m_463 + 9;
            int2 _9096 = int2(_73.get_width(), _73.get_height());
            int _9097 = _9096.x;
            uint4 _9111 = uint4((_73.read(uint2(int2(spvSMod(_9015, _9097), _9015 / _9097)), 0) * 255.0) + float4(0.5));
            float2 _8799 = ((float2(as_type<float>(((_8856.x | (_8856.y << 8u)) | (_8856.z << 16u)) | (_8856.w << 24u)), as_type<float>(((_8903.x | (_8903.y << 8u)) | (_8903.z << 16u)) | (_8903.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_8960.x | (_8960.y << 8u)) | (_8960.z << 16u)) | (_8960.w << 24u)), as_type<float>(((_9007.x | (_9007.y << 8u)) | (_9007.z << 16u)) | (_9007.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_9064.x | (_9064.y << 8u)) | (_9064.z << 16u)) | (_9064.w << 24u)), as_type<float>(((_9111.x | (_9111.y << 8u)) | (_9111.z << 16u)) | (_9111.w << 24u)));
            int2 _9167 = int2(_73.get_width(), _73.get_height());
            int _9168 = _9167.x;
            uint4 _9182 = uint4((_73.read(uint2(int2(spvSMod(_972, _9168), _972 / _9168)), 0) * 255.0) + float4(0.5));
            int _9133 = in.m_463 + 11;
            int2 _9214 = int2(_73.get_width(), _73.get_height());
            int _9215 = _9214.x;
            uint4 _9229 = uint4((_73.read(uint2(int2(spvSMod(_9133, _9215), _9133 / _9215)), 0) * 255.0) + float4(0.5));
            int _9119 = in.m_463 + 12;
            int2 _9271 = int2(_73.get_width(), _73.get_height());
            int _9272 = _9271.x;
            uint4 _9286 = uint4((_73.read(uint2(int2(spvSMod(_9119, _9272), _9119 / _9272)), 0) * 255.0) + float4(0.5));
            int _9237 = in.m_463 + 13;
            int2 _9318 = int2(_73.get_width(), _73.get_height());
            int _9319 = _9318.x;
            uint4 _9333 = uint4((_73.read(uint2(int2(spvSMod(_9237, _9319), _9237 / _9319)), 0) * 255.0) + float4(0.5));
            float4 _9125 = float4(as_type<float>(((_9182.x | (_9182.y << 8u)) | (_9182.z << 16u)) | (_9182.w << 24u)), as_type<float>(((_9229.x | (_9229.y << 8u)) | (_9229.z << 16u)) | (_9229.w << 24u)), as_type<float>(((_9286.x | (_9286.y << 8u)) | (_9286.z << 16u)) | (_9286.w << 24u)), as_type<float>(((_9333.x | (_9333.y << 8u)) | (_9333.z << 16u)) | (_9333.w << 24u)));
            float2 _1215 = fwidth(_8799);
            float2 _1216 = fast::max(_1215, float2(9.9999997473787516355514526367188e-05));
            float2 _1221 = _8799 - _9125.xy;
            float2 _1226 = fast::min(_1221, _9125.zw - _8799);
            float _1242 = fast::clamp((_1226.x / _1216.x) + 0.5, 0.0, 1.0) * fast::clamp((_1226.y / _1216.y) + 0.5, 0.0, 1.0);
            bool _1244 = _1242 <= 0.0;
            bool _1252;
            if (!_1244)
            {
                bool _17871;
                do
                {
                    int _9360 = in.m_463 + 1;
                    int2 _9509 = int2(_73.get_width(), _73.get_height());
                    int _9510 = _9509.x;
                    uint4 _9524 = uint4((_73.read(uint2(int2(spvSMod(_9360, _9510), _9360 / _9510)), 0) * 255.0) + float4(0.5));
                    int _9362 = int(((_9524.x | (_9524.y << 8u)) | (_9524.z << 16u)) | (_9524.w << 24u));
                    bool _17861;
                    bool _17872;
                    int _17845 = _9362;
                    for (;;)
                    {
                        if (_17845 != 0)
                        {
                            int _9369 = _17845 + 2;
                            int2 _9587 = int2(_73.get_width(), _73.get_height());
                            int _9588 = _9587.x;
                            uint4 _9602 = uint4((_73.read(uint2(int2(spvSMod(_9369, _9588), _9369 / _9588)), 0) * 255.0) + float4(0.5));
                            int _9553 = _17845 + 3;
                            int2 _9634 = int2(_73.get_width(), _73.get_height());
                            int _9635 = _9634.x;
                            uint4 _9649 = uint4((_73.read(uint2(int2(spvSMod(_9553, _9635), _9553 / _9635)), 0) * 255.0) + float4(0.5));
                            int _9536 = _17845 + 4;
                            int2 _9691 = int2(_73.get_width(), _73.get_height());
                            int _9692 = _9691.x;
                            uint4 _9706 = uint4((_73.read(uint2(int2(spvSMod(_9536, _9692), _9536 / _9692)), 0) * 255.0) + float4(0.5));
                            int _9657 = _17845 + 5;
                            int2 _9738 = int2(_73.get_width(), _73.get_height());
                            int _9739 = _9738.x;
                            uint4 _9753 = uint4((_73.read(uint2(int2(spvSMod(_9657, _9739), _9657 / _9739)), 0) * 255.0) + float4(0.5));
                            int _9543 = _17845 + 6;
                            int2 _9795 = int2(_73.get_width(), _73.get_height());
                            int _9796 = _9795.x;
                            uint4 _9810 = uint4((_73.read(uint2(int2(spvSMod(_9543, _9796), _9543 / _9796)), 0) * 255.0) + float4(0.5));
                            int _9761 = _17845 + 7;
                            int2 _9842 = int2(_73.get_width(), _73.get_height());
                            int _9843 = _9842.x;
                            uint4 _9857 = uint4((_73.read(uint2(int2(spvSMod(_9761, _9843), _9761 / _9843)), 0) * 255.0) + float4(0.5));
                            float2 _9545 = ((float2(as_type<float>(((_9602.x | (_9602.y << 8u)) | (_9602.z << 16u)) | (_9602.w << 24u)), as_type<float>(((_9649.x | (_9649.y << 8u)) | (_9649.z << 16u)) | (_9649.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_9706.x | (_9706.y << 8u)) | (_9706.z << 16u)) | (_9706.w << 24u)), as_type<float>(((_9753.x | (_9753.y << 8u)) | (_9753.z << 16u)) | (_9753.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_9810.x | (_9810.y << 8u)) | (_9810.z << 16u)) | (_9810.w << 24u)), as_type<float>(((_9857.x | (_9857.y << 8u)) | (_9857.z << 16u)) | (_9857.w << 24u)));
                            int _9373 = _17845 + 1;
                            int2 _9883 = int2(_73.get_width(), _73.get_height());
                            int _9884 = _9883.x;
                            uint4 _9898 = uint4((_73.read(uint2(int2(spvSMod(_9373, _9884), _9373 / _9884)), 0) * 255.0) + float4(0.5));
                            if (int(((_9898.x | (_9898.y << 8u)) | (_9898.z << 16u)) | (_9898.w << 24u)) == 1)
                            {
                                int _9379 = _17845 + 9;
                                int2 _9924 = int2(_73.get_width(), _73.get_height());
                                int _9925 = _9924.x;
                                uint4 _9939 = uint4((_73.read(uint2(int2(spvSMod(_9379, _9925), _9379 / _9925)), 0) * 255.0) + float4(0.5));
                                int _9381 = int(((_9939.x | (_9939.y << 8u)) | (_9939.z << 16u)) | (_9939.w << 24u));
                                int _9383 = _17845 + 10;
                                int _17852;
                                _17852 = 0;
                                int _18074;
                                for (int _17850 = _9383; _17850 < (_9383 + (_9381 * 4)); _17852 = _18074, _17850 += 4)
                                {
                                    int2 _9995 = int2(_73.get_width(), _73.get_height());
                                    int _9996 = _9995.x;
                                    uint4 _10010 = uint4((_73.read(uint2(int2(spvSMod(_17850, _9996), _17850 / _9996)), 0) * 255.0) + float4(0.5));
                                    float _9969 = as_type<float>(((_10010.x | (_10010.y << 8u)) | (_10010.z << 16u)) | (_10010.w << 24u));
                                    int _9961 = _17850 + 1;
                                    int2 _10042 = int2(_73.get_width(), _73.get_height());
                                    int _10043 = _10042.x;
                                    uint4 _10057 = uint4((_73.read(uint2(int2(spvSMod(_9961, _10043), _9961 / _10043)), 0) * 255.0) + float4(0.5));
                                    float _10016 = as_type<float>(((_10057.x | (_10057.y << 8u)) | (_10057.z << 16u)) | (_10057.w << 24u));
                                    int _9947 = _17850 + 2;
                                    int2 _10099 = int2(_73.get_width(), _73.get_height());
                                    int _10100 = _10099.x;
                                    uint4 _10114 = uint4((_73.read(uint2(int2(spvSMod(_9947, _10100), _9947 / _10100)), 0) * 255.0) + float4(0.5));
                                    int _10065 = _17850 + 3;
                                    int2 _10146 = int2(_73.get_width(), _73.get_height());
                                    int _10147 = _10146.x;
                                    uint4 _10161 = uint4((_73.read(uint2(int2(spvSMod(_10065, _10147), _10065 / _10147)), 0) * 255.0) + float4(0.5));
                                    float _10120 = as_type<float>(((_10161.x | (_10161.y << 8u)) | (_10161.z << 16u)) | (_10161.w << 24u));
                                    bool _9406 = (_10016 <= _9545.y) != (_10120 <= _9545.y);
                                    bool _9432;
                                    if (_9406)
                                    {
                                        _9432 = (_9969 + (((_9545.y - _10016) * (as_type<float>(((_10114.x | (_10114.y << 8u)) | (_10114.z << 16u)) | (_10114.w << 24u)) - _9969)) / (_10120 - _10016))) > _9545.x;
                                    }
                                    else
                                    {
                                        _9432 = _9406;
                                    }
                                    if (_9432)
                                    {
                                        _18074 = _17852 + ((_10120 > _10016) ? 1 : (-1));
                                    }
                                    else
                                    {
                                        _18074 = _17852;
                                    }
                                }
                                int _9448 = _17845 + 8;
                                int2 _10187 = int2(_73.get_width(), _73.get_height());
                                int _10188 = _10187.x;
                                uint4 _10202 = uint4((_73.read(uint2(int2(spvSMod(_9448, _10188), _9448 / _10188)), 0) * 255.0) + float4(0.5));
                                bool _17853;
                                if ((((_10202.x | (_10202.y << 8u)) | (_10202.z << 16u)) | (_10202.w << 24u)) == 0u)
                                {
                                    _17853 = _17852 == 0;
                                }
                                else
                                {
                                    _17853 = (_17852 & 1) == 0;
                                }
                                if (_17853)
                                {
                                    _17872 = false;
                                    _17861 = true;
                                    break;
                                }
                            }
                            else
                            {
                                int _9464 = _17845 + 8;
                                int2 _10258 = int2(_73.get_width(), _73.get_height());
                                int _10259 = _10258.x;
                                uint4 _10273 = uint4((_73.read(uint2(int2(spvSMod(_9464, _10259), _9464 / _10259)), 0) * 255.0) + float4(0.5));
                                int _10224 = _17845 + 9;
                                int2 _10305 = int2(_73.get_width(), _73.get_height());
                                int _10306 = _10305.x;
                                uint4 _10320 = uint4((_73.read(uint2(int2(spvSMod(_10224, _10306), _10224 / _10306)), 0) * 255.0) + float4(0.5));
                                int _10210 = _17845 + 10;
                                int2 _10362 = int2(_73.get_width(), _73.get_height());
                                int _10363 = _10362.x;
                                uint4 _10377 = uint4((_73.read(uint2(int2(spvSMod(_10210, _10363), _10210 / _10363)), 0) * 255.0) + float4(0.5));
                                int _10328 = _17845 + 11;
                                int2 _10409 = int2(_73.get_width(), _73.get_height());
                                int _10410 = _10409.x;
                                uint4 _10424 = uint4((_73.read(uint2(int2(spvSMod(_10328, _10410), _10328 / _10410)), 0) * 255.0) + float4(0.5));
                                float4 _10216 = float4(as_type<float>(((_10273.x | (_10273.y << 8u)) | (_10273.z << 16u)) | (_10273.w << 24u)), as_type<float>(((_10320.x | (_10320.y << 8u)) | (_10320.z << 16u)) | (_10320.w << 24u)), as_type<float>(((_10377.x | (_10377.y << 8u)) | (_10377.z << 16u)) | (_10377.w << 24u)), as_type<float>(((_10424.x | (_10424.y << 8u)) | (_10424.z << 16u)) | (_10424.w << 24u)));
                                int _9467 = _17845 + 12;
                                int2 _10480 = int2(_73.get_width(), _73.get_height());
                                int _10481 = _10480.x;
                                uint4 _10495 = uint4((_73.read(uint2(int2(spvSMod(_9467, _10481), _9467 / _10481)), 0) * 255.0) + float4(0.5));
                                int _10446 = _17845 + 13;
                                int2 _10527 = int2(_73.get_width(), _73.get_height());
                                int _10528 = _10527.x;
                                uint4 _10542 = uint4((_73.read(uint2(int2(spvSMod(_10446, _10528), _10446 / _10528)), 0) * 255.0) + float4(0.5));
                                int _10432 = _17845 + 14;
                                int2 _10584 = int2(_73.get_width(), _73.get_height());
                                int _10585 = _10584.x;
                                uint4 _10599 = uint4((_73.read(uint2(int2(spvSMod(_10432, _10585), _10432 / _10585)), 0) * 255.0) + float4(0.5));
                                int _10550 = _17845 + 15;
                                int2 _10631 = int2(_73.get_width(), _73.get_height());
                                int _10632 = _10631.x;
                                uint4 _10646 = uint4((_73.read(uint2(int2(spvSMod(_10550, _10632), _10550 / _10632)), 0) * 255.0) + float4(0.5));
                                bool _17849;
                                do
                                {
                                    bool _10663 = any(_9545 < _10216.xy);
                                    bool _10672;
                                    if (!_10663)
                                    {
                                        _10672 = any(_9545 >= _10216.zw);
                                    }
                                    else
                                    {
                                        _10672 = _10663;
                                    }
                                    if (_10672)
                                    {
                                        _17849 = false;
                                        break;
                                    }
                                    float2 _10680 = (_10216.zw - _10216.xy) * 0.5;
                                    float2 _10686 = _9545 - (_10216.xy + _10680);
                                    float _17848;
                                    if (_10686.y < 0.0)
                                    {
                                        _17848 = (_10686.x < 0.0) ? as_type<float>(((_10495.x | (_10495.y << 8u)) | (_10495.z << 16u)) | (_10495.w << 24u)) : as_type<float>(((_10542.x | (_10542.y << 8u)) | (_10542.z << 16u)) | (_10542.w << 24u));
                                    }
                                    else
                                    {
                                        _17848 = (_10686.x < 0.0) ? as_type<float>(((_10646.x | (_10646.y << 8u)) | (_10646.z << 16u)) | (_10646.w << 24u)) : as_type<float>(((_10599.x | (_10599.y << 8u)) | (_10599.z << 16u)) | (_10599.w << 24u));
                                    }
                                    float2 _10724 = fast::max((abs(_10686) - _10680) + float2(_17848), float2(0.0));
                                    _17849 = dot(_10724, _10724) <= (_17848 * _17848);
                                    break;
                                } while(false);
                                if (!_17849)
                                {
                                    _17872 = false;
                                    _17861 = true;
                                    break;
                                }
                            }
                            int2 _10759 = int2(_73.get_width(), _73.get_height());
                            int _10760 = _10759.x;
                            uint4 _10774 = uint4((_73.read(uint2(int2(spvSMod(_17845, _10760), _17845 / _10760)), 0) * 255.0) + float4(0.5));
                            _17845 = int(((_10774.x | (_10774.y << 8u)) | (_10774.z << 16u)) | (_10774.w << 24u));
                            continue;
                        }
                        else
                        {
                            _17872 = _17763;
                            _17861 = false;
                            break;
                        }
                    }
                    if (_17861)
                    {
                        _17871 = _17872;
                        break;
                    }
                    _17871 = true;
                    break;
                } while(false);
                _1252 = !_17871;
            }
            else
            {
                _1252 = _1244;
            }
            if (_1252)
            {
                discard_fragment();
            }
            int _1258 = in.m_463 + 2;
            int2 _10800 = int2(_73.get_width(), _73.get_height());
            int _10801 = _10800.x;
            uint4 _10815 = uint4((_73.read(uint2(int2(spvSMod(_1258, _10801), _1258 / _10801)), 0) * 255.0) + float4(0.5));
            int _1261 = int(((_10815.x | (_10815.y << 8u)) | (_10815.z << 16u)) | (_10815.w << 24u));
            float4 _17895;
            do
            {
                int2 _11017 = int2(_73.get_width(), _73.get_height());
                int _11018 = _11017.x;
                uint4 _11032 = uint4((_73.read(uint2(int2(spvSMod(_1261, _11018), _1261 / _11018)), 0) * 255.0) + float4(0.5));
                int _10847 = int(((_11032.x | (_11032.y << 8u)) | (_11032.z << 16u)) | (_11032.w << 24u));
                if (_10847 == 0)
                {
                    int _10852 = _1261 + 1;
                    int2 _11046 = int2(_73.get_width(), _73.get_height());
                    int _11047 = _11046.x;
                    _17895 = float4(uint4((_73.read(uint2(int2(spvSMod(_10852, _11047), _10852 / _11047)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _10857 = _1261 + 1;
                int2 _11103 = int2(_73.get_width(), _73.get_height());
                int _11104 = _11103.x;
                uint4 _11118 = uint4((_73.read(uint2(int2(spvSMod(_10857, _11104), _10857 / _11104)), 0) * 255.0) + float4(0.5));
                int _11069 = _1261 + 2;
                int2 _11150 = int2(_73.get_width(), _73.get_height());
                int _11151 = _11150.x;
                uint4 _11165 = uint4((_73.read(uint2(int2(spvSMod(_11069, _11151), _11069 / _11151)), 0) * 255.0) + float4(0.5));
                float2 _10859 = in.m_292 - float2(as_type<float>(((_11118.x | (_11118.y << 8u)) | (_11118.z << 16u)) | (_11118.w << 24u)), as_type<float>(((_11165.x | (_11165.y << 8u)) | (_11165.z << 16u)) | (_11165.w << 24u)));
                int _10861 = _1261 + 3;
                int2 _11207 = int2(_73.get_width(), _73.get_height());
                int _11208 = _11207.x;
                uint4 _11222 = uint4((_73.read(uint2(int2(spvSMod(_10861, _11208), _10861 / _11208)), 0) * 255.0) + float4(0.5));
                float _11181 = as_type<float>(((_11222.x | (_11222.y << 8u)) | (_11222.z << 16u)) | (_11222.w << 24u));
                int _11173 = _1261 + 4;
                int2 _11254 = int2(_73.get_width(), _73.get_height());
                int _11255 = _11254.x;
                uint4 _11269 = uint4((_73.read(uint2(int2(spvSMod(_11173, _11255), _11173 / _11255)), 0) * 255.0) + float4(0.5));
                float _17884;
                if (_10847 == 1)
                {
                    _17884 = dot(_10859, float2(_11181, as_type<float>(((_11269.x | (_11269.y << 8u)) | (_11269.z << 16u)) | (_11269.w << 24u))));
                }
                else
                {
                    float _17885;
                    if (_10847 == 2)
                    {
                        _17885 = length(_10859) * _11181;
                    }
                    else
                    {
                        _17885 = fract(((precise::atan2(_10859.y, _10859.x) * 0.15915493667125701904296875) + 0.5) - _11181);
                    }
                    _17884 = _17885;
                }
                int _10893 = _1261 + 5;
                int2 _11295 = int2(_73.get_width(), _73.get_height());
                int _11296 = _11295.x;
                uint4 _11310 = uint4((_73.read(uint2(int2(spvSMod(_10893, _11296), _10893 / _11296)), 0) * 255.0) + float4(0.5));
                int _10895 = int(((_11310.x | (_11310.y << 8u)) | (_11310.z << 16u)) | (_11310.w << 24u));
                float _17886;
                if (_10895 == 1)
                {
                    _17886 = fract(_17884);
                }
                else
                {
                    _17886 = _17884;
                }
                float _17887;
                if (_10895 == 2)
                {
                    _17887 = 1.0 - abs(mod(_17886, 2.0) - 1.0);
                }
                else
                {
                    _17887 = _17886;
                }
                int _10912 = _1261 + 6;
                int2 _11336 = int2(_73.get_width(), _73.get_height());
                int _11337 = _11336.x;
                uint4 _11351 = uint4((_73.read(uint2(int2(spvSMod(_10912, _11337), _10912 / _11337)), 0) * 255.0) + float4(0.5));
                int _10914 = int(((_11351.x | (_11351.y << 8u)) | (_11351.z << 16u)) | (_11351.w << 24u));
                int _10916 = _1261 + 7;
                if (_10914 == 0)
                {
                    _17895 = float4(0.0);
                    break;
                }
                if ((_10914 == 1) || (_17887 <= 0.0))
                {
                    int _10928 = _1261 + 8;
                    int2 _11365 = int2(_73.get_width(), _73.get_height());
                    int _11366 = _11365.x;
                    _17895 = float4(uint4((_73.read(uint2(int2(spvSMod(_10928, _11366), _10928 / _11366)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                if (_17887 >= 1.0)
                {
                    int _10938 = (_10916 + (2 * _10914)) - 1;
                    int2 _11394 = int2(_73.get_width(), _73.get_height());
                    int _11395 = _11394.x;
                    _17895 = float4(uint4((_73.read(uint2(int2(spvSMod(_10938, _11395), _10938 / _11395)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _17890;
                _17890 = _10916;
                int _17888 = 1;
                for (;;)
                {
                    bool _10946 = _17888 < (_10914 - 1);
                    bool _10954;
                    if (_10946)
                    {
                        int _10950 = _17890 + 2;
                        int2 _11441 = int2(_73.get_width(), _73.get_height());
                        int _11442 = _11441.x;
                        uint4 _11456 = uint4((_73.read(uint2(int2(spvSMod(_10950, _11442), _10950 / _11442)), 0) * 255.0) + float4(0.5));
                        _10954 = _17887 > as_type<float>(((_11456.x | (_11456.y << 8u)) | (_11456.z << 16u)) | (_11456.w << 24u));
                    }
                    else
                    {
                        _10954 = _10946;
                    }
                    if (_10954)
                    {
                        _17890 += 2;
                        _17888++;
                        continue;
                    }
                    else
                    {
                        break;
                    }
                }
                int2 _11488 = int2(_73.get_width(), _73.get_height());
                int _11489 = _11488.x;
                uint4 _11503 = uint4((_73.read(uint2(int2(spvSMod(_17890, _11489), _17890 / _11489)), 0) * 255.0) + float4(0.5));
                float _11462 = as_type<float>(((_11503.x | (_11503.y << 8u)) | (_11503.z << 16u)) | (_11503.w << 24u));
                int _10965 = _17890 + 2;
                int2 _11535 = int2(_73.get_width(), _73.get_height());
                int _11536 = _11535.x;
                uint4 _11550 = uint4((_73.read(uint2(int2(spvSMod(_10965, _11536), _10965 / _11536)), 0) * 255.0) + float4(0.5));
                float _11509 = as_type<float>(((_11550.x | (_11550.y << 8u)) | (_11550.z << 16u)) | (_11550.w << 24u));
                int _10968 = _17890 + 1;
                int2 _11564 = int2(_73.get_width(), _73.get_height());
                int _11565 = _11564.x;
                int _10971 = _17890 + 3;
                int2 _11593 = int2(_73.get_width(), _73.get_height());
                int _11594 = _11593.x;
                float _17893;
                if (_11509 > _11462)
                {
                    _17893 = fast::clamp((_17887 - _11462) / (_11509 - _11462), 0.0, 1.0);
                }
                else
                {
                    _17893 = 0.0;
                }
                _17895 = mix(float4(uint4((_73.read(uint2(int2(spvSMod(_10968, _11565), _10968 / _11565)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_73.read(uint2(int2(spvSMod(_10971, _11594), _10971 / _11594)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_17893));
                break;
            } while(false);
            int _1266 = in.m_463 + 14;
            int2 _11664 = int2(_73.get_width(), _73.get_height());
            int _11665 = _11664.x;
            uint4 _11679 = uint4((_73.read(uint2(int2(spvSMod(_1266, _11665), _1266 / _11665)), 0) * 255.0) + float4(0.5));
            int _11630 = in.m_463 + 15;
            int2 _11711 = int2(_73.get_width(), _73.get_height());
            int _11712 = _11711.x;
            uint4 _11726 = uint4((_73.read(uint2(int2(spvSMod(_11630, _11712), _11630 / _11712)), 0) * 255.0) + float4(0.5));
            int _11616 = in.m_463 + 16;
            int2 _11768 = int2(_73.get_width(), _73.get_height());
            int _11769 = _11768.x;
            uint4 _11783 = uint4((_73.read(uint2(int2(spvSMod(_11616, _11769), _11616 / _11769)), 0) * 255.0) + float4(0.5));
            int _11734 = in.m_463 + 17;
            int2 _11815 = int2(_73.get_width(), _73.get_height());
            int _11816 = _11815.x;
            uint4 _11830 = uint4((_73.read(uint2(int2(spvSMod(_11734, _11816), _11734 / _11816)), 0) * 255.0) + float4(0.5));
            float4 _11622 = float4(as_type<float>(((_11679.x | (_11679.y << 8u)) | (_11679.z << 16u)) | (_11679.w << 24u)), as_type<float>(((_11726.x | (_11726.y << 8u)) | (_11726.z << 16u)) | (_11726.w << 24u)), as_type<float>(((_11783.x | (_11783.y << 8u)) | (_11783.z << 16u)) | (_11783.w << 24u)), as_type<float>(((_11830.x | (_11830.y << 8u)) | (_11830.z << 16u)) | (_11830.w << 24u)));
            float4 _1289 = _1281.sample(_1281Smplr, mix(_11622.xy, _11622.zw, _1221 / (_9125.zw - _9125.xy)));
            float4 _17896;
            if (_1193)
            {
                _17896 = _17895 * _1289;
            }
            else
            {
                if (!_1195)
                {
                    int _1311 = in.m_463 + 3;
                    int2 _11862 = int2(_73.get_width(), _73.get_height());
                    int _11863 = _11862.x;
                    uint4 _11877 = uint4((_73.read(uint2(int2(spvSMod(_1311, _11863), _1311 / _11863)), 0) * 255.0) + float4(0.5));
                    float _1315 = as_type<float>(((_11877.x | (_11877.y << 8u)) | (_11877.z << 16u)) | (_11877.w << 24u)) * _1242;
                    out.m_966 = float4((_17895.xyz * _1289.xyz) * _1315, (_17895.w * _1289.w) * _1315);
                    break;
                }
                float4 _17343 = _17895;
                _17343.w = _17895.w * _1289.w;
                _17896 = _17343;
            }
            int _1340 = in.m_463 + 3;
            int2 _11909 = int2(_73.get_width(), _73.get_height());
            int _11910 = _11909.x;
            uint4 _11924 = uint4((_73.read(uint2(int2(spvSMod(_1340, _11910), _1340 / _11910)), 0) * 255.0) + float4(0.5));
            out.m_966 = float4(_17896.xyz, (_17896.w * as_type<float>(((_11924.x | (_11924.y << 8u)) | (_11924.z << 16u)) | (_11924.w << 24u))) * _1242);
            break;
        }
        float _17706;
        _17706 = 0.0;
        bool _17757;
        float _18042;
        bool _17760;
        for (int _17705 = 0; _17705 < 4; _17760 = _17757, _17706 = _18042, _17705++)
        {
            float2 _1374 = in.m_292 + ((float2(float(_17705 & 1), float(_17705 >> 1)) * 0.5) - float2(0.25));
            bool _17786;
            do
            {
                do
                {
                    int _12139 = in.m_463 + 1;
                    int2 _12288 = int2(_73.get_width(), _73.get_height());
                    int _12289 = _12288.x;
                    uint4 _12303 = uint4((_73.read(uint2(int2(spvSMod(_12139, _12289), _12139 / _12289)), 0) * 255.0) + float4(0.5));
                    int _12141 = int(((_12303.x | (_12303.y << 8u)) | (_12303.z << 16u)) | (_12303.w << 24u));
                    bool _17747;
                    bool _17758;
                    int _17731 = _12141;
                    for (;;)
                    {
                        if (_17731 != 0)
                        {
                            int _12148 = _17731 + 2;
                            int2 _12366 = int2(_73.get_width(), _73.get_height());
                            int _12367 = _12366.x;
                            uint4 _12381 = uint4((_73.read(uint2(int2(spvSMod(_12148, _12367), _12148 / _12367)), 0) * 255.0) + float4(0.5));
                            int _12332 = _17731 + 3;
                            int2 _12413 = int2(_73.get_width(), _73.get_height());
                            int _12414 = _12413.x;
                            uint4 _12428 = uint4((_73.read(uint2(int2(spvSMod(_12332, _12414), _12332 / _12414)), 0) * 255.0) + float4(0.5));
                            int _12315 = _17731 + 4;
                            int2 _12470 = int2(_73.get_width(), _73.get_height());
                            int _12471 = _12470.x;
                            uint4 _12485 = uint4((_73.read(uint2(int2(spvSMod(_12315, _12471), _12315 / _12471)), 0) * 255.0) + float4(0.5));
                            int _12436 = _17731 + 5;
                            int2 _12517 = int2(_73.get_width(), _73.get_height());
                            int _12518 = _12517.x;
                            uint4 _12532 = uint4((_73.read(uint2(int2(spvSMod(_12436, _12518), _12436 / _12518)), 0) * 255.0) + float4(0.5));
                            int _12322 = _17731 + 6;
                            int2 _12574 = int2(_73.get_width(), _73.get_height());
                            int _12575 = _12574.x;
                            uint4 _12589 = uint4((_73.read(uint2(int2(spvSMod(_12322, _12575), _12322 / _12575)), 0) * 255.0) + float4(0.5));
                            int _12540 = _17731 + 7;
                            int2 _12621 = int2(_73.get_width(), _73.get_height());
                            int _12622 = _12621.x;
                            uint4 _12636 = uint4((_73.read(uint2(int2(spvSMod(_12540, _12622), _12540 / _12622)), 0) * 255.0) + float4(0.5));
                            float2 _12324 = ((float2(as_type<float>(((_12381.x | (_12381.y << 8u)) | (_12381.z << 16u)) | (_12381.w << 24u)), as_type<float>(((_12428.x | (_12428.y << 8u)) | (_12428.z << 16u)) | (_12428.w << 24u))) * _1374.x) + (float2(as_type<float>(((_12485.x | (_12485.y << 8u)) | (_12485.z << 16u)) | (_12485.w << 24u)), as_type<float>(((_12532.x | (_12532.y << 8u)) | (_12532.z << 16u)) | (_12532.w << 24u))) * _1374.y)) + float2(as_type<float>(((_12589.x | (_12589.y << 8u)) | (_12589.z << 16u)) | (_12589.w << 24u)), as_type<float>(((_12636.x | (_12636.y << 8u)) | (_12636.z << 16u)) | (_12636.w << 24u)));
                            int _12152 = _17731 + 1;
                            int2 _12662 = int2(_73.get_width(), _73.get_height());
                            int _12663 = _12662.x;
                            uint4 _12677 = uint4((_73.read(uint2(int2(spvSMod(_12152, _12663), _12152 / _12663)), 0) * 255.0) + float4(0.5));
                            if (int(((_12677.x | (_12677.y << 8u)) | (_12677.z << 16u)) | (_12677.w << 24u)) == 1)
                            {
                                int _12158 = _17731 + 9;
                                int2 _12703 = int2(_73.get_width(), _73.get_height());
                                int _12704 = _12703.x;
                                uint4 _12718 = uint4((_73.read(uint2(int2(spvSMod(_12158, _12704), _12158 / _12704)), 0) * 255.0) + float4(0.5));
                                int _12160 = int(((_12718.x | (_12718.y << 8u)) | (_12718.z << 16u)) | (_12718.w << 24u));
                                int _12162 = _17731 + 10;
                                int _17738;
                                _17738 = 0;
                                int _18045;
                                for (int _17736 = _12162; _17736 < (_12162 + (_12160 * 4)); _17738 = _18045, _17736 += 4)
                                {
                                    int2 _12774 = int2(_73.get_width(), _73.get_height());
                                    int _12775 = _12774.x;
                                    uint4 _12789 = uint4((_73.read(uint2(int2(spvSMod(_17736, _12775), _17736 / _12775)), 0) * 255.0) + float4(0.5));
                                    float _12748 = as_type<float>(((_12789.x | (_12789.y << 8u)) | (_12789.z << 16u)) | (_12789.w << 24u));
                                    int _12740 = _17736 + 1;
                                    int2 _12821 = int2(_73.get_width(), _73.get_height());
                                    int _12822 = _12821.x;
                                    uint4 _12836 = uint4((_73.read(uint2(int2(spvSMod(_12740, _12822), _12740 / _12822)), 0) * 255.0) + float4(0.5));
                                    float _12795 = as_type<float>(((_12836.x | (_12836.y << 8u)) | (_12836.z << 16u)) | (_12836.w << 24u));
                                    int _12726 = _17736 + 2;
                                    int2 _12878 = int2(_73.get_width(), _73.get_height());
                                    int _12879 = _12878.x;
                                    uint4 _12893 = uint4((_73.read(uint2(int2(spvSMod(_12726, _12879), _12726 / _12879)), 0) * 255.0) + float4(0.5));
                                    int _12844 = _17736 + 3;
                                    int2 _12925 = int2(_73.get_width(), _73.get_height());
                                    int _12926 = _12925.x;
                                    uint4 _12940 = uint4((_73.read(uint2(int2(spvSMod(_12844, _12926), _12844 / _12926)), 0) * 255.0) + float4(0.5));
                                    float _12899 = as_type<float>(((_12940.x | (_12940.y << 8u)) | (_12940.z << 16u)) | (_12940.w << 24u));
                                    bool _12185 = (_12795 <= _12324.y) != (_12899 <= _12324.y);
                                    bool _12211;
                                    if (_12185)
                                    {
                                        _12211 = (_12748 + (((_12324.y - _12795) * (as_type<float>(((_12893.x | (_12893.y << 8u)) | (_12893.z << 16u)) | (_12893.w << 24u)) - _12748)) / (_12899 - _12795))) > _12324.x;
                                    }
                                    else
                                    {
                                        _12211 = _12185;
                                    }
                                    if (_12211)
                                    {
                                        _18045 = _17738 + ((_12899 > _12795) ? 1 : (-1));
                                    }
                                    else
                                    {
                                        _18045 = _17738;
                                    }
                                }
                                int _12227 = _17731 + 8;
                                int2 _12966 = int2(_73.get_width(), _73.get_height());
                                int _12967 = _12966.x;
                                uint4 _12981 = uint4((_73.read(uint2(int2(spvSMod(_12227, _12967), _12227 / _12967)), 0) * 255.0) + float4(0.5));
                                bool _17739;
                                if ((((_12981.x | (_12981.y << 8u)) | (_12981.z << 16u)) | (_12981.w << 24u)) == 0u)
                                {
                                    _17739 = _17738 == 0;
                                }
                                else
                                {
                                    _17739 = (_17738 & 1) == 0;
                                }
                                if (_17739)
                                {
                                    _17758 = false;
                                    _17747 = true;
                                    break;
                                }
                            }
                            else
                            {
                                int _12243 = _17731 + 8;
                                int2 _13037 = int2(_73.get_width(), _73.get_height());
                                int _13038 = _13037.x;
                                uint4 _13052 = uint4((_73.read(uint2(int2(spvSMod(_12243, _13038), _12243 / _13038)), 0) * 255.0) + float4(0.5));
                                int _13003 = _17731 + 9;
                                int2 _13084 = int2(_73.get_width(), _73.get_height());
                                int _13085 = _13084.x;
                                uint4 _13099 = uint4((_73.read(uint2(int2(spvSMod(_13003, _13085), _13003 / _13085)), 0) * 255.0) + float4(0.5));
                                int _12989 = _17731 + 10;
                                int2 _13141 = int2(_73.get_width(), _73.get_height());
                                int _13142 = _13141.x;
                                uint4 _13156 = uint4((_73.read(uint2(int2(spvSMod(_12989, _13142), _12989 / _13142)), 0) * 255.0) + float4(0.5));
                                int _13107 = _17731 + 11;
                                int2 _13188 = int2(_73.get_width(), _73.get_height());
                                int _13189 = _13188.x;
                                uint4 _13203 = uint4((_73.read(uint2(int2(spvSMod(_13107, _13189), _13107 / _13189)), 0) * 255.0) + float4(0.5));
                                float4 _12995 = float4(as_type<float>(((_13052.x | (_13052.y << 8u)) | (_13052.z << 16u)) | (_13052.w << 24u)), as_type<float>(((_13099.x | (_13099.y << 8u)) | (_13099.z << 16u)) | (_13099.w << 24u)), as_type<float>(((_13156.x | (_13156.y << 8u)) | (_13156.z << 16u)) | (_13156.w << 24u)), as_type<float>(((_13203.x | (_13203.y << 8u)) | (_13203.z << 16u)) | (_13203.w << 24u)));
                                int _12246 = _17731 + 12;
                                int2 _13259 = int2(_73.get_width(), _73.get_height());
                                int _13260 = _13259.x;
                                uint4 _13274 = uint4((_73.read(uint2(int2(spvSMod(_12246, _13260), _12246 / _13260)), 0) * 255.0) + float4(0.5));
                                int _13225 = _17731 + 13;
                                int2 _13306 = int2(_73.get_width(), _73.get_height());
                                int _13307 = _13306.x;
                                uint4 _13321 = uint4((_73.read(uint2(int2(spvSMod(_13225, _13307), _13225 / _13307)), 0) * 255.0) + float4(0.5));
                                int _13211 = _17731 + 14;
                                int2 _13363 = int2(_73.get_width(), _73.get_height());
                                int _13364 = _13363.x;
                                uint4 _13378 = uint4((_73.read(uint2(int2(spvSMod(_13211, _13364), _13211 / _13364)), 0) * 255.0) + float4(0.5));
                                int _13329 = _17731 + 15;
                                int2 _13410 = int2(_73.get_width(), _73.get_height());
                                int _13411 = _13410.x;
                                uint4 _13425 = uint4((_73.read(uint2(int2(spvSMod(_13329, _13411), _13329 / _13411)), 0) * 255.0) + float4(0.5));
                                bool _17735;
                                do
                                {
                                    bool _13442 = any(_12324 < _12995.xy);
                                    bool _13451;
                                    if (!_13442)
                                    {
                                        _13451 = any(_12324 >= _12995.zw);
                                    }
                                    else
                                    {
                                        _13451 = _13442;
                                    }
                                    if (_13451)
                                    {
                                        _17735 = false;
                                        break;
                                    }
                                    float2 _13459 = (_12995.zw - _12995.xy) * 0.5;
                                    float2 _13465 = _12324 - (_12995.xy + _13459);
                                    float _17734;
                                    if (_13465.y < 0.0)
                                    {
                                        _17734 = (_13465.x < 0.0) ? as_type<float>(((_13274.x | (_13274.y << 8u)) | (_13274.z << 16u)) | (_13274.w << 24u)) : as_type<float>(((_13321.x | (_13321.y << 8u)) | (_13321.z << 16u)) | (_13321.w << 24u));
                                    }
                                    else
                                    {
                                        _17734 = (_13465.x < 0.0) ? as_type<float>(((_13425.x | (_13425.y << 8u)) | (_13425.z << 16u)) | (_13425.w << 24u)) : as_type<float>(((_13378.x | (_13378.y << 8u)) | (_13378.z << 16u)) | (_13378.w << 24u));
                                    }
                                    float2 _13503 = fast::max((abs(_13465) - _13459) + float2(_17734), float2(0.0));
                                    _17735 = dot(_13503, _13503) <= (_17734 * _17734);
                                    break;
                                } while(false);
                                if (!_17735)
                                {
                                    _17758 = false;
                                    _17747 = true;
                                    break;
                                }
                            }
                            int2 _13538 = int2(_73.get_width(), _73.get_height());
                            int _13539 = _13538.x;
                            uint4 _13553 = uint4((_73.read(uint2(int2(spvSMod(_17731, _13539), _17731 / _13539)), 0) * 255.0) + float4(0.5));
                            _17731 = int(((_13553.x | (_13553.y << 8u)) | (_13553.z << 16u)) | (_13553.w << 24u));
                            continue;
                        }
                        else
                        {
                            _17758 = _17760;
                            _17747 = false;
                            break;
                        }
                    }
                    if (_17747)
                    {
                        _17757 = _17758;
                        break;
                    }
                    _17757 = true;
                    break;
                } while(false);
                if (!_17757)
                {
                    _17786 = false;
                    break;
                }
                int _11960 = in.m_463 + 4;
                int2 _13616 = int2(_73.get_width(), _73.get_height());
                int _13617 = _13616.x;
                uint4 _13631 = uint4((_73.read(uint2(int2(spvSMod(_11960, _13617), _11960 / _13617)), 0) * 255.0) + float4(0.5));
                int _13582 = in.m_463 + 5;
                int2 _13663 = int2(_73.get_width(), _73.get_height());
                int _13664 = _13663.x;
                uint4 _13678 = uint4((_73.read(uint2(int2(spvSMod(_13582, _13664), _13582 / _13664)), 0) * 255.0) + float4(0.5));
                int _13565 = in.m_463 + 6;
                int2 _13720 = int2(_73.get_width(), _73.get_height());
                int _13721 = _13720.x;
                uint4 _13735 = uint4((_73.read(uint2(int2(spvSMod(_13565, _13721), _13565 / _13721)), 0) * 255.0) + float4(0.5));
                int _13686 = in.m_463 + 7;
                int2 _13767 = int2(_73.get_width(), _73.get_height());
                int _13768 = _13767.x;
                uint4 _13782 = uint4((_73.read(uint2(int2(spvSMod(_13686, _13768), _13686 / _13768)), 0) * 255.0) + float4(0.5));
                int _13572 = in.m_463 + 8;
                int2 _13824 = int2(_73.get_width(), _73.get_height());
                int _13825 = _13824.x;
                uint4 _13839 = uint4((_73.read(uint2(int2(spvSMod(_13572, _13825), _13572 / _13825)), 0) * 255.0) + float4(0.5));
                int _13790 = in.m_463 + 9;
                int2 _13871 = int2(_73.get_width(), _73.get_height());
                int _13872 = _13871.x;
                uint4 _13886 = uint4((_73.read(uint2(int2(spvSMod(_13790, _13872), _13790 / _13872)), 0) * 255.0) + float4(0.5));
                float2 _13574 = ((float2(as_type<float>(((_13631.x | (_13631.y << 8u)) | (_13631.z << 16u)) | (_13631.w << 24u)), as_type<float>(((_13678.x | (_13678.y << 8u)) | (_13678.z << 16u)) | (_13678.w << 24u))) * _1374.x) + (float2(as_type<float>(((_13735.x | (_13735.y << 8u)) | (_13735.z << 16u)) | (_13735.w << 24u)), as_type<float>(((_13782.x | (_13782.y << 8u)) | (_13782.z << 16u)) | (_13782.w << 24u))) * _1374.y)) + float2(as_type<float>(((_13839.x | (_13839.y << 8u)) | (_13839.z << 16u)) | (_13839.w << 24u)), as_type<float>(((_13886.x | (_13886.y << 8u)) | (_13886.z << 16u)) | (_13886.w << 24u)));
                int2 _13942 = int2(_73.get_width(), _73.get_height());
                int _13943 = _13942.x;
                uint4 _13957 = uint4((_73.read(uint2(int2(spvSMod(_972, _13943), _972 / _13943)), 0) * 255.0) + float4(0.5));
                int _13908 = in.m_463 + 11;
                int2 _13989 = int2(_73.get_width(), _73.get_height());
                int _13990 = _13989.x;
                uint4 _14004 = uint4((_73.read(uint2(int2(spvSMod(_13908, _13990), _13908 / _13990)), 0) * 255.0) + float4(0.5));
                int _13894 = in.m_463 + 12;
                int2 _14046 = int2(_73.get_width(), _73.get_height());
                int _14047 = _14046.x;
                uint4 _14061 = uint4((_73.read(uint2(int2(spvSMod(_13894, _14047), _13894 / _14047)), 0) * 255.0) + float4(0.5));
                int _14012 = in.m_463 + 13;
                int2 _14093 = int2(_73.get_width(), _73.get_height());
                int _14094 = _14093.x;
                uint4 _14108 = uint4((_73.read(uint2(int2(spvSMod(_14012, _14094), _14012 / _14094)), 0) * 255.0) + float4(0.5));
                float4 _13900 = float4(as_type<float>(((_13957.x | (_13957.y << 8u)) | (_13957.z << 16u)) | (_13957.w << 24u)), as_type<float>(((_14004.x | (_14004.y << 8u)) | (_14004.z << 16u)) | (_14004.w << 24u)), as_type<float>(((_14061.x | (_14061.y << 8u)) | (_14061.z << 16u)) | (_14061.w << 24u)), as_type<float>(((_14108.x | (_14108.y << 8u)) | (_14108.z << 16u)) | (_14108.w << 24u)));
                if (_877 == 3)
                {
                    int _11969 = in.m_463 + 16;
                    int _11971 = in.m_463 + 14;
                    int2 _14134 = int2(_73.get_width(), _73.get_height());
                    int _14135 = _14134.x;
                    uint4 _14149 = uint4((_73.read(uint2(int2(spvSMod(_11971, _14135), _11971 / _14135)), 0) * 255.0) + float4(0.5));
                    int _11975 = _11969 + (int(((_14149.x | (_14149.y << 8u)) | (_14149.z << 16u)) | (_14149.w << 24u)) * 4);
                    int _17781;
                    _17781 = 0;
                    int _18067;
                    for (int _17780 = _11969; _17780 < _11975; _17781 = _18067, _17780 += 4)
                    {
                        int2 _14205 = int2(_73.get_width(), _73.get_height());
                        int _14206 = _14205.x;
                        uint4 _14220 = uint4((_73.read(uint2(int2(spvSMod(_17780, _14206), _17780 / _14206)), 0) * 255.0) + float4(0.5));
                        float _14179 = as_type<float>(((_14220.x | (_14220.y << 8u)) | (_14220.z << 16u)) | (_14220.w << 24u));
                        int _14171 = _17780 + 1;
                        int2 _14252 = int2(_73.get_width(), _73.get_height());
                        int _14253 = _14252.x;
                        uint4 _14267 = uint4((_73.read(uint2(int2(spvSMod(_14171, _14253), _14171 / _14253)), 0) * 255.0) + float4(0.5));
                        float _14226 = as_type<float>(((_14267.x | (_14267.y << 8u)) | (_14267.z << 16u)) | (_14267.w << 24u));
                        int _14157 = _17780 + 2;
                        int2 _14309 = int2(_73.get_width(), _73.get_height());
                        int _14310 = _14309.x;
                        uint4 _14324 = uint4((_73.read(uint2(int2(spvSMod(_14157, _14310), _14157 / _14310)), 0) * 255.0) + float4(0.5));
                        int _14275 = _17780 + 3;
                        int2 _14356 = int2(_73.get_width(), _73.get_height());
                        int _14357 = _14356.x;
                        uint4 _14371 = uint4((_73.read(uint2(int2(spvSMod(_14275, _14357), _14275 / _14357)), 0) * 255.0) + float4(0.5));
                        float _14330 = as_type<float>(((_14371.x | (_14371.y << 8u)) | (_14371.z << 16u)) | (_14371.w << 24u));
                        bool _11996 = (_14226 <= _13574.y) != (_14330 <= _13574.y);
                        bool _12022;
                        if (_11996)
                        {
                            _12022 = (_14179 + (((_13574.y - _14226) * (as_type<float>(((_14324.x | (_14324.y << 8u)) | (_14324.z << 16u)) | (_14324.w << 24u)) - _14179)) / (_14330 - _14226))) > _13574.x;
                        }
                        else
                        {
                            _12022 = _11996;
                        }
                        if (_12022)
                        {
                            _18067 = _17781 + ((_14330 > _14226) ? 1 : (-1));
                        }
                        else
                        {
                            _18067 = _17781;
                        }
                    }
                    int _12038 = in.m_463 + 15;
                    int2 _14397 = int2(_73.get_width(), _73.get_height());
                    int _14398 = _14397.x;
                    uint4 _14412 = uint4((_73.read(uint2(int2(spvSMod(_12038, _14398), _12038 / _14398)), 0) * 255.0) + float4(0.5));
                    bool _17782;
                    if ((((_14412.x | (_14412.y << 8u)) | (_14412.z << 16u)) | (_14412.w << 24u)) == 0u)
                    {
                        _17782 = _17781 != 0;
                    }
                    else
                    {
                        _17782 = (_17781 & 1) != 0;
                    }
                    _17786 = _17782;
                    break;
                }
                if (_1199 || _879)
                {
                    bool _12067 = all(_13574 >= _13900.xy);
                    bool _12075;
                    if (_12067)
                    {
                        _12075 = all(_13574 < _13900.zw);
                    }
                    else
                    {
                        _12075 = _12067;
                    }
                    _17786 = _12075;
                    break;
                }
                int _12078 = in.m_463 + 14;
                int2 _14468 = int2(_73.get_width(), _73.get_height());
                int _14469 = _14468.x;
                uint4 _14483 = uint4((_73.read(uint2(int2(spvSMod(_12078, _14469), _12078 / _14469)), 0) * 255.0) + float4(0.5));
                float _14442 = as_type<float>(((_14483.x | (_14483.y << 8u)) | (_14483.z << 16u)) | (_14483.w << 24u));
                int _14434 = in.m_463 + 15;
                int2 _14515 = int2(_73.get_width(), _73.get_height());
                int _14516 = _14515.x;
                uint4 _14530 = uint4((_73.read(uint2(int2(spvSMod(_14434, _14516), _14434 / _14516)), 0) * 255.0) + float4(0.5));
                float _14489 = as_type<float>(((_14530.x | (_14530.y << 8u)) | (_14530.z << 16u)) | (_14530.w << 24u));
                int _14420 = in.m_463 + 16;
                int2 _14572 = int2(_73.get_width(), _73.get_height());
                int _14573 = _14572.x;
                uint4 _14587 = uint4((_73.read(uint2(int2(spvSMod(_14420, _14573), _14420 / _14573)), 0) * 255.0) + float4(0.5));
                float _14546 = as_type<float>(((_14587.x | (_14587.y << 8u)) | (_14587.z << 16u)) | (_14587.w << 24u));
                int _14538 = in.m_463 + 17;
                int2 _14619 = int2(_73.get_width(), _73.get_height());
                int _14620 = _14619.x;
                uint4 _14634 = uint4((_73.read(uint2(int2(spvSMod(_14538, _14620), _14538 / _14620)), 0) * 255.0) + float4(0.5));
                float _14593 = as_type<float>(((_14634.x | (_14634.y << 8u)) | (_14634.z << 16u)) | (_14634.w << 24u));
                bool _17775;
                do
                {
                    bool _14651 = any(_13574 < _13900.xy);
                    bool _14660;
                    if (!_14651)
                    {
                        _14660 = any(_13574 >= _13900.zw);
                    }
                    else
                    {
                        _14660 = _14651;
                    }
                    if (_14660)
                    {
                        _17775 = false;
                        break;
                    }
                    float2 _14668 = (_13900.zw - _13900.xy) * 0.5;
                    float2 _14674 = _13574 - (_13900.xy + _14668);
                    float _17774;
                    if (_14674.y < 0.0)
                    {
                        _17774 = (_14674.x < 0.0) ? _14442 : _14489;
                    }
                    else
                    {
                        _17774 = (_14674.x < 0.0) ? _14593 : _14546;
                    }
                    float2 _14712 = fast::max((abs(_14674) - _14668) + float2(_17774), float2(0.0));
                    _17775 = dot(_14712, _14712) <= (_17774 * _17774);
                    break;
                } while(false);
                if (!_17775)
                {
                    _17786 = false;
                    break;
                }
                if (_877 != 2)
                {
                    _17786 = true;
                    break;
                }
                int _12092 = in.m_463 + 18;
                int2 _14753 = int2(_73.get_width(), _73.get_height());
                int _14754 = _14753.x;
                uint4 _14768 = uint4((_73.read(uint2(int2(spvSMod(_12092, _14754), _12092 / _14754)), 0) * 255.0) + float4(0.5));
                float _14727 = as_type<float>(((_14768.x | (_14768.y << 8u)) | (_14768.z << 16u)) | (_14768.w << 24u));
                float _12097 = -_14727;
                float4 _12101 = _13900 + float4(_14727, _14727, _12097, _12097);
                float4 _12107 = fast::max(float4(_14442, _14489, _14546, _14593) - float4(_14727), float4(0.0));
                bool _17779;
                do
                {
                    float2 _14783 = _12101.xy;
                    bool _14785 = any(_13574 < _14783);
                    bool _14794;
                    if (!_14785)
                    {
                        _14794 = any(_13574 >= _12101.zw);
                    }
                    else
                    {
                        _14794 = _14785;
                    }
                    if (_14794)
                    {
                        _17779 = false;
                        break;
                    }
                    float2 _14802 = (_12101.zw - _14783) * 0.5;
                    float2 _14808 = _13574 - (_14783 + _14802);
                    float _17778;
                    if (_14808.y < 0.0)
                    {
                        float _17777;
                        if (_14808.x < 0.0)
                        {
                            _17777 = _12107.x;
                        }
                        else
                        {
                            _17777 = _12107.y;
                        }
                        _17778 = _17777;
                    }
                    else
                    {
                        float _17776;
                        if (_14808.x < 0.0)
                        {
                            _17776 = _12107.w;
                        }
                        else
                        {
                            _17776 = _12107.z;
                        }
                        _17778 = _17776;
                    }
                    float2 _14846 = fast::max((abs(_14808) - _14802) + float2(_17778), float2(0.0));
                    _17779 = dot(_14846, _14846) <= (_17778 * _17778);
                    break;
                } while(false);
                _17786 = !_17779;
                break;
            } while(false);
            if (_17786)
            {
                _18042 = _17706 + 0.25;
            }
            else
            {
                _18042 = _17706;
            }
        }
        if (_17706 == 0.0)
        {
            discard_fragment();
        }
        int _1394 = in.m_463 + 2;
        int2 _14881 = int2(_73.get_width(), _73.get_height());
        int _14882 = _14881.x;
        uint4 _14896 = uint4((_73.read(uint2(int2(spvSMod(_1394, _14882), _1394 / _14882)), 0) * 255.0) + float4(0.5));
        int _1397 = int(((_14896.x | (_14896.y << 8u)) | (_14896.z << 16u)) | (_14896.w << 24u));
        float4 _17718;
        do
        {
            int2 _15098 = int2(_73.get_width(), _73.get_height());
            int _15099 = _15098.x;
            uint4 _15113 = uint4((_73.read(uint2(int2(spvSMod(_1397, _15099), _1397 / _15099)), 0) * 255.0) + float4(0.5));
            int _14928 = int(((_15113.x | (_15113.y << 8u)) | (_15113.z << 16u)) | (_15113.w << 24u));
            if (_14928 == 0)
            {
                int _14933 = _1397 + 1;
                int2 _15127 = int2(_73.get_width(), _73.get_height());
                int _15128 = _15127.x;
                _17718 = float4(uint4((_73.read(uint2(int2(spvSMod(_14933, _15128), _14933 / _15128)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            int _14938 = _1397 + 1;
            int2 _15184 = int2(_73.get_width(), _73.get_height());
            int _15185 = _15184.x;
            uint4 _15199 = uint4((_73.read(uint2(int2(spvSMod(_14938, _15185), _14938 / _15185)), 0) * 255.0) + float4(0.5));
            int _15150 = _1397 + 2;
            int2 _15231 = int2(_73.get_width(), _73.get_height());
            int _15232 = _15231.x;
            uint4 _15246 = uint4((_73.read(uint2(int2(spvSMod(_15150, _15232), _15150 / _15232)), 0) * 255.0) + float4(0.5));
            float2 _14940 = in.m_292 - float2(as_type<float>(((_15199.x | (_15199.y << 8u)) | (_15199.z << 16u)) | (_15199.w << 24u)), as_type<float>(((_15246.x | (_15246.y << 8u)) | (_15246.z << 16u)) | (_15246.w << 24u)));
            int _14942 = _1397 + 3;
            int2 _15288 = int2(_73.get_width(), _73.get_height());
            int _15289 = _15288.x;
            uint4 _15303 = uint4((_73.read(uint2(int2(spvSMod(_14942, _15289), _14942 / _15289)), 0) * 255.0) + float4(0.5));
            float _15262 = as_type<float>(((_15303.x | (_15303.y << 8u)) | (_15303.z << 16u)) | (_15303.w << 24u));
            int _15254 = _1397 + 4;
            int2 _15335 = int2(_73.get_width(), _73.get_height());
            int _15336 = _15335.x;
            uint4 _15350 = uint4((_73.read(uint2(int2(spvSMod(_15254, _15336), _15254 / _15336)), 0) * 255.0) + float4(0.5));
            float _17707;
            if (_14928 == 1)
            {
                _17707 = dot(_14940, float2(_15262, as_type<float>(((_15350.x | (_15350.y << 8u)) | (_15350.z << 16u)) | (_15350.w << 24u))));
            }
            else
            {
                float _17708;
                if (_14928 == 2)
                {
                    _17708 = length(_14940) * _15262;
                }
                else
                {
                    _17708 = fract(((precise::atan2(_14940.y, _14940.x) * 0.15915493667125701904296875) + 0.5) - _15262);
                }
                _17707 = _17708;
            }
            int _14974 = _1397 + 5;
            int2 _15376 = int2(_73.get_width(), _73.get_height());
            int _15377 = _15376.x;
            uint4 _15391 = uint4((_73.read(uint2(int2(spvSMod(_14974, _15377), _14974 / _15377)), 0) * 255.0) + float4(0.5));
            int _14976 = int(((_15391.x | (_15391.y << 8u)) | (_15391.z << 16u)) | (_15391.w << 24u));
            float _17709;
            if (_14976 == 1)
            {
                _17709 = fract(_17707);
            }
            else
            {
                _17709 = _17707;
            }
            float _17710;
            if (_14976 == 2)
            {
                _17710 = 1.0 - abs(mod(_17709, 2.0) - 1.0);
            }
            else
            {
                _17710 = _17709;
            }
            int _14993 = _1397 + 6;
            int2 _15417 = int2(_73.get_width(), _73.get_height());
            int _15418 = _15417.x;
            uint4 _15432 = uint4((_73.read(uint2(int2(spvSMod(_14993, _15418), _14993 / _15418)), 0) * 255.0) + float4(0.5));
            int _14995 = int(((_15432.x | (_15432.y << 8u)) | (_15432.z << 16u)) | (_15432.w << 24u));
            int _14997 = _1397 + 7;
            if (_14995 == 0)
            {
                _17718 = float4(0.0);
                break;
            }
            if ((_14995 == 1) || (_17710 <= 0.0))
            {
                int _15009 = _1397 + 8;
                int2 _15446 = int2(_73.get_width(), _73.get_height());
                int _15447 = _15446.x;
                _17718 = float4(uint4((_73.read(uint2(int2(spvSMod(_15009, _15447), _15009 / _15447)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            if (_17710 >= 1.0)
            {
                int _15019 = (_14997 + (2 * _14995)) - 1;
                int2 _15475 = int2(_73.get_width(), _73.get_height());
                int _15476 = _15475.x;
                _17718 = float4(uint4((_73.read(uint2(int2(spvSMod(_15019, _15476), _15019 / _15476)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            int _17713;
            _17713 = _14997;
            int _17711 = 1;
            for (;;)
            {
                bool _15027 = _17711 < (_14995 - 1);
                bool _15035;
                if (_15027)
                {
                    int _15031 = _17713 + 2;
                    int2 _15522 = int2(_73.get_width(), _73.get_height());
                    int _15523 = _15522.x;
                    uint4 _15537 = uint4((_73.read(uint2(int2(spvSMod(_15031, _15523), _15031 / _15523)), 0) * 255.0) + float4(0.5));
                    _15035 = _17710 > as_type<float>(((_15537.x | (_15537.y << 8u)) | (_15537.z << 16u)) | (_15537.w << 24u));
                }
                else
                {
                    _15035 = _15027;
                }
                if (_15035)
                {
                    _17713 += 2;
                    _17711++;
                    continue;
                }
                else
                {
                    break;
                }
            }
            int2 _15569 = int2(_73.get_width(), _73.get_height());
            int _15570 = _15569.x;
            uint4 _15584 = uint4((_73.read(uint2(int2(spvSMod(_17713, _15570), _17713 / _15570)), 0) * 255.0) + float4(0.5));
            float _15543 = as_type<float>(((_15584.x | (_15584.y << 8u)) | (_15584.z << 16u)) | (_15584.w << 24u));
            int _15046 = _17713 + 2;
            int2 _15616 = int2(_73.get_width(), _73.get_height());
            int _15617 = _15616.x;
            uint4 _15631 = uint4((_73.read(uint2(int2(spvSMod(_15046, _15617), _15046 / _15617)), 0) * 255.0) + float4(0.5));
            float _15590 = as_type<float>(((_15631.x | (_15631.y << 8u)) | (_15631.z << 16u)) | (_15631.w << 24u));
            int _15049 = _17713 + 1;
            int2 _15645 = int2(_73.get_width(), _73.get_height());
            int _15646 = _15645.x;
            int _15052 = _17713 + 3;
            int2 _15674 = int2(_73.get_width(), _73.get_height());
            int _15675 = _15674.x;
            float _17716;
            if (_15590 > _15543)
            {
                _17716 = fast::clamp((_17710 - _15543) / (_15590 - _15543), 0.0, 1.0);
            }
            else
            {
                _17716 = 0.0;
            }
            _17718 = mix(float4(uint4((_73.read(uint2(int2(spvSMod(_15049, _15646), _15049 / _15646)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_73.read(uint2(int2(spvSMod(_15052, _15675), _15052 / _15675)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_17716));
            break;
        } while(false);
        float4 _17727;
        if (_1199)
        {
            int2 _15745 = int2(_73.get_width(), _73.get_height());
            int _15746 = _15745.x;
            uint4 _15760 = uint4((_73.read(uint2(int2(spvSMod(_972, _15746), _972 / _15746)), 0) * 255.0) + float4(0.5));
            int _15711 = in.m_463 + 11;
            int2 _15792 = int2(_73.get_width(), _73.get_height());
            int _15793 = _15792.x;
            uint4 _15807 = uint4((_73.read(uint2(int2(spvSMod(_15711, _15793), _15711 / _15793)), 0) * 255.0) + float4(0.5));
            int _15697 = in.m_463 + 12;
            int2 _15849 = int2(_73.get_width(), _73.get_height());
            int _15850 = _15849.x;
            uint4 _15864 = uint4((_73.read(uint2(int2(spvSMod(_15697, _15850), _15697 / _15850)), 0) * 255.0) + float4(0.5));
            int _15815 = in.m_463 + 13;
            int2 _15896 = int2(_73.get_width(), _73.get_height());
            int _15897 = _15896.x;
            uint4 _15911 = uint4((_73.read(uint2(int2(spvSMod(_15815, _15897), _15815 / _15897)), 0) * 255.0) + float4(0.5));
            float4 _15703 = float4(as_type<float>(((_15760.x | (_15760.y << 8u)) | (_15760.z << 16u)) | (_15760.w << 24u)), as_type<float>(((_15807.x | (_15807.y << 8u)) | (_15807.z << 16u)) | (_15807.w << 24u)), as_type<float>(((_15864.x | (_15864.y << 8u)) | (_15864.z << 16u)) | (_15864.w << 24u)), as_type<float>(((_15911.x | (_15911.y << 8u)) | (_15911.z << 16u)) | (_15911.w << 24u)));
            int _1416 = in.m_463 + 14;
            int2 _15967 = int2(_73.get_width(), _73.get_height());
            int _15968 = _15967.x;
            uint4 _15982 = uint4((_73.read(uint2(int2(spvSMod(_1416, _15968), _1416 / _15968)), 0) * 255.0) + float4(0.5));
            int _15933 = in.m_463 + 15;
            int2 _16014 = int2(_73.get_width(), _73.get_height());
            int _16015 = _16014.x;
            uint4 _16029 = uint4((_73.read(uint2(int2(spvSMod(_15933, _16015), _15933 / _16015)), 0) * 255.0) + float4(0.5));
            int _15919 = in.m_463 + 16;
            int2 _16071 = int2(_73.get_width(), _73.get_height());
            int _16072 = _16071.x;
            uint4 _16086 = uint4((_73.read(uint2(int2(spvSMod(_15919, _16072), _15919 / _16072)), 0) * 255.0) + float4(0.5));
            int _16037 = in.m_463 + 17;
            int2 _16118 = int2(_73.get_width(), _73.get_height());
            int _16119 = _16118.x;
            uint4 _16133 = uint4((_73.read(uint2(int2(spvSMod(_16037, _16119), _16037 / _16119)), 0) * 255.0) + float4(0.5));
            float4 _15925 = float4(as_type<float>(((_15982.x | (_15982.y << 8u)) | (_15982.z << 16u)) | (_15982.w << 24u)), as_type<float>(((_16029.x | (_16029.y << 8u)) | (_16029.z << 16u)) | (_16029.w << 24u)), as_type<float>(((_16086.x | (_16086.y << 8u)) | (_16086.z << 16u)) | (_16086.w << 24u)), as_type<float>(((_16133.x | (_16133.y << 8u)) | (_16133.z << 16u)) | (_16133.w << 24u)));
            int _1421 = in.m_463 + 4;
            int2 _16196 = int2(_73.get_width(), _73.get_height());
            int _16197 = _16196.x;
            uint4 _16211 = uint4((_73.read(uint2(int2(spvSMod(_1421, _16197), _1421 / _16197)), 0) * 255.0) + float4(0.5));
            int _16162 = in.m_463 + 5;
            int2 _16243 = int2(_73.get_width(), _73.get_height());
            int _16244 = _16243.x;
            uint4 _16258 = uint4((_73.read(uint2(int2(spvSMod(_16162, _16244), _16162 / _16244)), 0) * 255.0) + float4(0.5));
            int _16145 = in.m_463 + 6;
            int2 _16300 = int2(_73.get_width(), _73.get_height());
            int _16301 = _16300.x;
            uint4 _16315 = uint4((_73.read(uint2(int2(spvSMod(_16145, _16301), _16145 / _16301)), 0) * 255.0) + float4(0.5));
            int _16266 = in.m_463 + 7;
            int2 _16347 = int2(_73.get_width(), _73.get_height());
            int _16348 = _16347.x;
            uint4 _16362 = uint4((_73.read(uint2(int2(spvSMod(_16266, _16348), _16266 / _16348)), 0) * 255.0) + float4(0.5));
            int _16152 = in.m_463 + 8;
            int2 _16404 = int2(_73.get_width(), _73.get_height());
            int _16405 = _16404.x;
            uint4 _16419 = uint4((_73.read(uint2(int2(spvSMod(_16152, _16405), _16152 / _16405)), 0) * 255.0) + float4(0.5));
            int _16370 = in.m_463 + 9;
            int2 _16451 = int2(_73.get_width(), _73.get_height());
            int _16452 = _16451.x;
            uint4 _16466 = uint4((_73.read(uint2(int2(spvSMod(_16370, _16452), _16370 / _16452)), 0) * 255.0) + float4(0.5));
            float2 _1428 = (((float2(as_type<float>(((_16211.x | (_16211.y << 8u)) | (_16211.z << 16u)) | (_16211.w << 24u)), as_type<float>(((_16258.x | (_16258.y << 8u)) | (_16258.z << 16u)) | (_16258.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_16315.x | (_16315.y << 8u)) | (_16315.z << 16u)) | (_16315.w << 24u)), as_type<float>(((_16362.x | (_16362.y << 8u)) | (_16362.z << 16u)) | (_16362.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_16419.x | (_16419.y << 8u)) | (_16419.z << 16u)) | (_16419.w << 24u)), as_type<float>(((_16466.x | (_16466.y << 8u)) | (_16466.z << 16u)) | (_16466.w << 24u)))) - _15703.xy;
            float4 _1443 = _1281.sample(_1281Smplr, mix(_15925.xy, _15925.zw, _1428 / (_15703.zw - _15703.xy)));
            float4 _17728;
            if (_1193)
            {
                _17728 = _17718 * _1443;
            }
            else
            {
                if (!_1195)
                {
                    int _1465 = in.m_463 + 3;
                    int2 _16498 = int2(_73.get_width(), _73.get_height());
                    int _16499 = _16498.x;
                    uint4 _16513 = uint4((_73.read(uint2(int2(spvSMod(_1465, _16499), _1465 / _16499)), 0) * 255.0) + float4(0.5));
                    float _1469 = as_type<float>(((_16513.x | (_16513.y << 8u)) | (_16513.z << 16u)) | (_16513.w << 24u)) * _17706;
                    out.m_966 = float4((_17718.xyz * _1443.xyz) * _1469, (_17718.w * _1443.w) * _1469);
                    break;
                }
                float4 _17693 = _17718;
                _17693.w = _17718.w * _1443.w;
                _17728 = _17693;
            }
            _17727 = _17728;
        }
        else
        {
            _17727 = _17718;
        }
        int _1494 = in.m_463 + 3;
        int2 _16545 = int2(_73.get_width(), _73.get_height());
        int _16546 = _16545.x;
        uint4 _16560 = uint4((_73.read(uint2(int2(spvSMod(_1494, _16546), _1494 / _16546)), 0) * 255.0) + float4(0.5));
        out.m_966 = float4(_17727.xyz, (_17727.w * as_type<float>(((_16560.x | (_16560.y << 8u)) | (_16560.z << 16u)) | (_16560.w << 24u))) * _17706);
        break;
    } while(false);
    return out;
}

