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

constant bool _10702 = {};

struct main0_out
{
    float4 m_966 [[color(0)]];
};

struct main0_in
{
    float2 m_292 [[user(locn0)]];
    int m_463 [[user(locn1)]];
};

fragment main0_out main0(main0_in in [[stage_in]], texture2d<float> _73 [[texture(0)]], texture2d<float> _1168 [[texture(1)]], sampler _73Smplr [[sampler(0)]], sampler _1168Smplr [[sampler(1)]])
{
    main0_out out = {};
    do
    {
        int2 _1287 = int2(_73.get_width(), _73.get_height());
        int _1288 = _1287.x;
        uint4 _1302 = uint4((_73.read(uint2(int2(spvSMod(in.m_463, _1288), in.m_463 / _1288)), 0) * 255.0) + float4(0.5));
        int _877 = int(((_1302.x | (_1302.y << 8u)) | (_1302.z << 16u)) | (_1302.w << 24u));
        bool _879 = _877 == 0;
        bool _888;
        if (_879)
        {
            int _883 = in.m_463 + 1;
            int2 _1328 = int2(_73.get_width(), _73.get_height());
            int _1329 = _1328.x;
            uint4 _1343 = uint4((_73.read(uint2(int2(spvSMod(_883, _1329), _883 / _1329)), 0) * 255.0) + float4(0.5));
            _888 = int(((_1343.x | (_1343.y << 8u)) | (_1343.z << 16u)) | (_1343.w << 24u)) == 0;
        }
        else
        {
            _888 = _879;
        }
        if (_888)
        {
            int _893 = in.m_463 + 2;
            int2 _1369 = int2(_73.get_width(), _73.get_height());
            int _1370 = _1369.x;
            uint4 _1384 = uint4((_73.read(uint2(int2(spvSMod(_893, _1370), _893 / _1370)), 0) * 255.0) + float4(0.5));
            int _896 = int(((_1384.x | (_1384.y << 8u)) | (_1384.z << 16u)) | (_1384.w << 24u));
            int2 _1410 = int2(_73.get_width(), _73.get_height());
            int _1411 = _1410.x;
            uint4 _1425 = uint4((_73.read(uint2(int2(spvSMod(_896, _1411), _896 / _1411)), 0) * 255.0) + float4(0.5));
            if (int(((_1425.x | (_1425.y << 8u)) | (_1425.z << 16u)) | (_1425.w << 24u)) == 0)
            {
                int _906 = in.m_463 + 10;
                int2 _1481 = int2(_73.get_width(), _73.get_height());
                int _1482 = _1481.x;
                uint4 _1496 = uint4((_73.read(uint2(int2(spvSMod(_906, _1482), _906 / _1482)), 0) * 255.0) + float4(0.5));
                int _1447 = in.m_463 + 11;
                int2 _1528 = int2(_73.get_width(), _73.get_height());
                int _1529 = _1528.x;
                uint4 _1543 = uint4((_73.read(uint2(int2(spvSMod(_1447, _1529), _1447 / _1529)), 0) * 255.0) + float4(0.5));
                int _1433 = in.m_463 + 12;
                int2 _1585 = int2(_73.get_width(), _73.get_height());
                int _1586 = _1585.x;
                uint4 _1600 = uint4((_73.read(uint2(int2(spvSMod(_1433, _1586), _1433 / _1586)), 0) * 255.0) + float4(0.5));
                int _1551 = in.m_463 + 13;
                int2 _1632 = int2(_73.get_width(), _73.get_height());
                int _1633 = _1632.x;
                uint4 _1647 = uint4((_73.read(uint2(int2(spvSMod(_1551, _1633), _1551 / _1633)), 0) * 255.0) + float4(0.5));
                float4 _1439 = float4(as_type<float>(((_1496.x | (_1496.y << 8u)) | (_1496.z << 16u)) | (_1496.w << 24u)), as_type<float>(((_1543.x | (_1543.y << 8u)) | (_1543.z << 16u)) | (_1543.w << 24u)), as_type<float>(((_1600.x | (_1600.y << 8u)) | (_1600.z << 16u)) | (_1600.w << 24u)), as_type<float>(((_1647.x | (_1647.y << 8u)) | (_1647.z << 16u)) | (_1647.w << 24u)));
                int _911 = in.m_463 + 4;
                int2 _1710 = int2(_73.get_width(), _73.get_height());
                int _1711 = _1710.x;
                uint4 _1725 = uint4((_73.read(uint2(int2(spvSMod(_911, _1711), _911 / _1711)), 0) * 255.0) + float4(0.5));
                int _1676 = in.m_463 + 5;
                int2 _1757 = int2(_73.get_width(), _73.get_height());
                int _1758 = _1757.x;
                uint4 _1772 = uint4((_73.read(uint2(int2(spvSMod(_1676, _1758), _1676 / _1758)), 0) * 255.0) + float4(0.5));
                int _1659 = in.m_463 + 6;
                int2 _1814 = int2(_73.get_width(), _73.get_height());
                int _1815 = _1814.x;
                uint4 _1829 = uint4((_73.read(uint2(int2(spvSMod(_1659, _1815), _1659 / _1815)), 0) * 255.0) + float4(0.5));
                int _1780 = in.m_463 + 7;
                int2 _1861 = int2(_73.get_width(), _73.get_height());
                int _1862 = _1861.x;
                uint4 _1876 = uint4((_73.read(uint2(int2(spvSMod(_1780, _1862), _1780 / _1862)), 0) * 255.0) + float4(0.5));
                int _1666 = in.m_463 + 8;
                int2 _1918 = int2(_73.get_width(), _73.get_height());
                int _1919 = _1918.x;
                uint4 _1933 = uint4((_73.read(uint2(int2(spvSMod(_1666, _1919), _1666 / _1919)), 0) * 255.0) + float4(0.5));
                int _1884 = in.m_463 + 9;
                int2 _1965 = int2(_73.get_width(), _73.get_height());
                int _1966 = _1965.x;
                uint4 _1980 = uint4((_73.read(uint2(int2(spvSMod(_1884, _1966), _1884 / _1966)), 0) * 255.0) + float4(0.5));
                float2 _1668 = ((float2(as_type<float>(((_1725.x | (_1725.y << 8u)) | (_1725.z << 16u)) | (_1725.w << 24u)), as_type<float>(((_1772.x | (_1772.y << 8u)) | (_1772.z << 16u)) | (_1772.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_1829.x | (_1829.y << 8u)) | (_1829.z << 16u)) | (_1829.w << 24u)), as_type<float>(((_1876.x | (_1876.y << 8u)) | (_1876.z << 16u)) | (_1876.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_1933.x | (_1933.y << 8u)) | (_1933.z << 16u)) | (_1933.w << 24u)), as_type<float>(((_1980.x | (_1980.y << 8u)) | (_1980.z << 16u)) | (_1980.w << 24u)));
                bool _920 = all(_1668 >= _1439.xy);
                bool _928;
                if (_920)
                {
                    _928 = all(_1668 < _1439.zw);
                }
                else
                {
                    _928 = _920;
                }
                if (_928)
                {
                    int _933 = _896 + 1;
                    int2 _1994 = int2(_73.get_width(), _73.get_height());
                    int _1995 = _1994.x;
                    float4 _1988 = float4(uint4((_73.read(uint2(int2(spvSMod(_933, _1995), _933 / _1995)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    float2 _950 = fast::clamp(fast::min(_1668 - _1439.xy, _1439.zw - _1668) + float2(0.5), float2(0.0), float2(1.0));
                    int _952 = in.m_463 + 3;
                    int2 _2041 = int2(_73.get_width(), _73.get_height());
                    int _2042 = _2041.x;
                    uint4 _2056 = uint4((_73.read(uint2(int2(spvSMod(_952, _2042), _952 / _2042)), 0) * 255.0) + float4(0.5));
                    _1988.w = _1988.w * ((as_type<float>(((_2056.x | (_2056.y << 8u)) | (_2056.z << 16u)) | (_2056.w << 24u)) * _950.x) * _950.y);
                    out.m_966 = _1988;
                    break;
                }
                discard_fragment();
            }
        }
        int _972 = in.m_463 + 10;
        if (_877 == 2)
        {
            int _979 = in.m_463 + 4;
            int2 _2119 = int2(_73.get_width(), _73.get_height());
            int _2120 = _2119.x;
            uint4 _2134 = uint4((_73.read(uint2(int2(spvSMod(_979, _2120), _979 / _2120)), 0) * 255.0) + float4(0.5));
            int _2085 = in.m_463 + 5;
            int2 _2166 = int2(_73.get_width(), _73.get_height());
            int _2167 = _2166.x;
            uint4 _2181 = uint4((_73.read(uint2(int2(spvSMod(_2085, _2167), _2085 / _2167)), 0) * 255.0) + float4(0.5));
            int _2068 = in.m_463 + 6;
            int2 _2223 = int2(_73.get_width(), _73.get_height());
            int _2224 = _2223.x;
            uint4 _2238 = uint4((_73.read(uint2(int2(spvSMod(_2068, _2224), _2068 / _2224)), 0) * 255.0) + float4(0.5));
            int _2189 = in.m_463 + 7;
            int2 _2270 = int2(_73.get_width(), _73.get_height());
            int _2271 = _2270.x;
            uint4 _2285 = uint4((_73.read(uint2(int2(spvSMod(_2189, _2271), _2189 / _2271)), 0) * 255.0) + float4(0.5));
            int _2075 = in.m_463 + 8;
            int2 _2327 = int2(_73.get_width(), _73.get_height());
            int _2328 = _2327.x;
            uint4 _2342 = uint4((_73.read(uint2(int2(spvSMod(_2075, _2328), _2075 / _2328)), 0) * 255.0) + float4(0.5));
            int _2293 = in.m_463 + 9;
            int2 _2374 = int2(_73.get_width(), _73.get_height());
            int _2375 = _2374.x;
            uint4 _2389 = uint4((_73.read(uint2(int2(spvSMod(_2293, _2375), _2293 / _2375)), 0) * 255.0) + float4(0.5));
            float2 _2077 = ((float2(as_type<float>(((_2134.x | (_2134.y << 8u)) | (_2134.z << 16u)) | (_2134.w << 24u)), as_type<float>(((_2181.x | (_2181.y << 8u)) | (_2181.z << 16u)) | (_2181.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_2238.x | (_2238.y << 8u)) | (_2238.z << 16u)) | (_2238.w << 24u)), as_type<float>(((_2285.x | (_2285.y << 8u)) | (_2285.z << 16u)) | (_2285.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_2342.x | (_2342.y << 8u)) | (_2342.z << 16u)) | (_2342.w << 24u)), as_type<float>(((_2389.x | (_2389.y << 8u)) | (_2389.z << 16u)) | (_2389.w << 24u)));
            bool _10810;
            do
            {
                int _2416 = in.m_463 + 1;
                int2 _2565 = int2(_73.get_width(), _73.get_height());
                int _2566 = _2565.x;
                uint4 _2580 = uint4((_73.read(uint2(int2(spvSMod(_2416, _2566), _2416 / _2566)), 0) * 255.0) + float4(0.5));
                int _2418 = int(((_2580.x | (_2580.y << 8u)) | (_2580.z << 16u)) | (_2580.w << 24u));
                bool _10800;
                bool _10811;
                int _10784 = _2418;
                for (;;)
                {
                    if (_10784 != 0)
                    {
                        int _2425 = _10784 + 2;
                        int2 _2643 = int2(_73.get_width(), _73.get_height());
                        int _2644 = _2643.x;
                        uint4 _2658 = uint4((_73.read(uint2(int2(spvSMod(_2425, _2644), _2425 / _2644)), 0) * 255.0) + float4(0.5));
                        int _2609 = _10784 + 3;
                        int2 _2690 = int2(_73.get_width(), _73.get_height());
                        int _2691 = _2690.x;
                        uint4 _2705 = uint4((_73.read(uint2(int2(spvSMod(_2609, _2691), _2609 / _2691)), 0) * 255.0) + float4(0.5));
                        int _2592 = _10784 + 4;
                        int2 _2747 = int2(_73.get_width(), _73.get_height());
                        int _2748 = _2747.x;
                        uint4 _2762 = uint4((_73.read(uint2(int2(spvSMod(_2592, _2748), _2592 / _2748)), 0) * 255.0) + float4(0.5));
                        int _2713 = _10784 + 5;
                        int2 _2794 = int2(_73.get_width(), _73.get_height());
                        int _2795 = _2794.x;
                        uint4 _2809 = uint4((_73.read(uint2(int2(spvSMod(_2713, _2795), _2713 / _2795)), 0) * 255.0) + float4(0.5));
                        int _2599 = _10784 + 6;
                        int2 _2851 = int2(_73.get_width(), _73.get_height());
                        int _2852 = _2851.x;
                        uint4 _2866 = uint4((_73.read(uint2(int2(spvSMod(_2599, _2852), _2599 / _2852)), 0) * 255.0) + float4(0.5));
                        int _2817 = _10784 + 7;
                        int2 _2898 = int2(_73.get_width(), _73.get_height());
                        int _2899 = _2898.x;
                        uint4 _2913 = uint4((_73.read(uint2(int2(spvSMod(_2817, _2899), _2817 / _2899)), 0) * 255.0) + float4(0.5));
                        float2 _2601 = ((float2(as_type<float>(((_2658.x | (_2658.y << 8u)) | (_2658.z << 16u)) | (_2658.w << 24u)), as_type<float>(((_2705.x | (_2705.y << 8u)) | (_2705.z << 16u)) | (_2705.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_2762.x | (_2762.y << 8u)) | (_2762.z << 16u)) | (_2762.w << 24u)), as_type<float>(((_2809.x | (_2809.y << 8u)) | (_2809.z << 16u)) | (_2809.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_2866.x | (_2866.y << 8u)) | (_2866.z << 16u)) | (_2866.w << 24u)), as_type<float>(((_2913.x | (_2913.y << 8u)) | (_2913.z << 16u)) | (_2913.w << 24u)));
                        int _2429 = _10784 + 1;
                        int2 _2939 = int2(_73.get_width(), _73.get_height());
                        int _2940 = _2939.x;
                        uint4 _2954 = uint4((_73.read(uint2(int2(spvSMod(_2429, _2940), _2429 / _2940)), 0) * 255.0) + float4(0.5));
                        if (int(((_2954.x | (_2954.y << 8u)) | (_2954.z << 16u)) | (_2954.w << 24u)) == 1)
                        {
                            int _2435 = _10784 + 9;
                            int2 _2980 = int2(_73.get_width(), _73.get_height());
                            int _2981 = _2980.x;
                            uint4 _2995 = uint4((_73.read(uint2(int2(spvSMod(_2435, _2981), _2435 / _2981)), 0) * 255.0) + float4(0.5));
                            int _2437 = int(((_2995.x | (_2995.y << 8u)) | (_2995.z << 16u)) | (_2995.w << 24u));
                            int _2439 = _10784 + 10;
                            int _10791;
                            _10791 = 0;
                            int _10876;
                            for (int _10789 = _2439; _10789 < (_2439 + (_2437 * 4)); _10791 = _10876, _10789 += 4)
                            {
                                int2 _3051 = int2(_73.get_width(), _73.get_height());
                                int _3052 = _3051.x;
                                uint4 _3066 = uint4((_73.read(uint2(int2(spvSMod(_10789, _3052), _10789 / _3052)), 0) * 255.0) + float4(0.5));
                                float _3025 = as_type<float>(((_3066.x | (_3066.y << 8u)) | (_3066.z << 16u)) | (_3066.w << 24u));
                                int _3017 = _10789 + 1;
                                int2 _3098 = int2(_73.get_width(), _73.get_height());
                                int _3099 = _3098.x;
                                uint4 _3113 = uint4((_73.read(uint2(int2(spvSMod(_3017, _3099), _3017 / _3099)), 0) * 255.0) + float4(0.5));
                                float _3072 = as_type<float>(((_3113.x | (_3113.y << 8u)) | (_3113.z << 16u)) | (_3113.w << 24u));
                                int _3003 = _10789 + 2;
                                int2 _3155 = int2(_73.get_width(), _73.get_height());
                                int _3156 = _3155.x;
                                uint4 _3170 = uint4((_73.read(uint2(int2(spvSMod(_3003, _3156), _3003 / _3156)), 0) * 255.0) + float4(0.5));
                                int _3121 = _10789 + 3;
                                int2 _3202 = int2(_73.get_width(), _73.get_height());
                                int _3203 = _3202.x;
                                uint4 _3217 = uint4((_73.read(uint2(int2(spvSMod(_3121, _3203), _3121 / _3203)), 0) * 255.0) + float4(0.5));
                                float _3176 = as_type<float>(((_3217.x | (_3217.y << 8u)) | (_3217.z << 16u)) | (_3217.w << 24u));
                                bool _2462 = (_3072 <= _2601.y) != (_3176 <= _2601.y);
                                bool _2488;
                                if (_2462)
                                {
                                    _2488 = (_3025 + (((_2601.y - _3072) * (as_type<float>(((_3170.x | (_3170.y << 8u)) | (_3170.z << 16u)) | (_3170.w << 24u)) - _3025)) / (_3176 - _3072))) > _2601.x;
                                }
                                else
                                {
                                    _2488 = _2462;
                                }
                                if (_2488)
                                {
                                    _10876 = _10791 + ((_3176 > _3072) ? 1 : (-1));
                                }
                                else
                                {
                                    _10876 = _10791;
                                }
                            }
                            int _2504 = _10784 + 8;
                            int2 _3243 = int2(_73.get_width(), _73.get_height());
                            int _3244 = _3243.x;
                            uint4 _3258 = uint4((_73.read(uint2(int2(spvSMod(_2504, _3244), _2504 / _3244)), 0) * 255.0) + float4(0.5));
                            bool _10792;
                            if ((((_3258.x | (_3258.y << 8u)) | (_3258.z << 16u)) | (_3258.w << 24u)) == 0u)
                            {
                                _10792 = _10791 == 0;
                            }
                            else
                            {
                                _10792 = (_10791 & 1) == 0;
                            }
                            if (_10792)
                            {
                                _10811 = false;
                                _10800 = true;
                                break;
                            }
                        }
                        else
                        {
                            int _2520 = _10784 + 8;
                            int2 _3314 = int2(_73.get_width(), _73.get_height());
                            int _3315 = _3314.x;
                            uint4 _3329 = uint4((_73.read(uint2(int2(spvSMod(_2520, _3315), _2520 / _3315)), 0) * 255.0) + float4(0.5));
                            int _3280 = _10784 + 9;
                            int2 _3361 = int2(_73.get_width(), _73.get_height());
                            int _3362 = _3361.x;
                            uint4 _3376 = uint4((_73.read(uint2(int2(spvSMod(_3280, _3362), _3280 / _3362)), 0) * 255.0) + float4(0.5));
                            int _3266 = _10784 + 10;
                            int2 _3418 = int2(_73.get_width(), _73.get_height());
                            int _3419 = _3418.x;
                            uint4 _3433 = uint4((_73.read(uint2(int2(spvSMod(_3266, _3419), _3266 / _3419)), 0) * 255.0) + float4(0.5));
                            int _3384 = _10784 + 11;
                            int2 _3465 = int2(_73.get_width(), _73.get_height());
                            int _3466 = _3465.x;
                            uint4 _3480 = uint4((_73.read(uint2(int2(spvSMod(_3384, _3466), _3384 / _3466)), 0) * 255.0) + float4(0.5));
                            float4 _3272 = float4(as_type<float>(((_3329.x | (_3329.y << 8u)) | (_3329.z << 16u)) | (_3329.w << 24u)), as_type<float>(((_3376.x | (_3376.y << 8u)) | (_3376.z << 16u)) | (_3376.w << 24u)), as_type<float>(((_3433.x | (_3433.y << 8u)) | (_3433.z << 16u)) | (_3433.w << 24u)), as_type<float>(((_3480.x | (_3480.y << 8u)) | (_3480.z << 16u)) | (_3480.w << 24u)));
                            int _2523 = _10784 + 12;
                            int2 _3536 = int2(_73.get_width(), _73.get_height());
                            int _3537 = _3536.x;
                            uint4 _3551 = uint4((_73.read(uint2(int2(spvSMod(_2523, _3537), _2523 / _3537)), 0) * 255.0) + float4(0.5));
                            int _3502 = _10784 + 13;
                            int2 _3583 = int2(_73.get_width(), _73.get_height());
                            int _3584 = _3583.x;
                            uint4 _3598 = uint4((_73.read(uint2(int2(spvSMod(_3502, _3584), _3502 / _3584)), 0) * 255.0) + float4(0.5));
                            int _3488 = _10784 + 14;
                            int2 _3640 = int2(_73.get_width(), _73.get_height());
                            int _3641 = _3640.x;
                            uint4 _3655 = uint4((_73.read(uint2(int2(spvSMod(_3488, _3641), _3488 / _3641)), 0) * 255.0) + float4(0.5));
                            int _3606 = _10784 + 15;
                            int2 _3687 = int2(_73.get_width(), _73.get_height());
                            int _3688 = _3687.x;
                            uint4 _3702 = uint4((_73.read(uint2(int2(spvSMod(_3606, _3688), _3606 / _3688)), 0) * 255.0) + float4(0.5));
                            bool _10788;
                            do
                            {
                                bool _3719 = any(_2601 < _3272.xy);
                                bool _3728;
                                if (!_3719)
                                {
                                    _3728 = any(_2601 >= _3272.zw);
                                }
                                else
                                {
                                    _3728 = _3719;
                                }
                                if (_3728)
                                {
                                    _10788 = false;
                                    break;
                                }
                                float2 _3736 = (_3272.zw - _3272.xy) * 0.5;
                                float2 _3742 = _2601 - (_3272.xy + _3736);
                                float _10787;
                                if (_3742.y < 0.0)
                                {
                                    _10787 = (_3742.x < 0.0) ? as_type<float>(((_3551.x | (_3551.y << 8u)) | (_3551.z << 16u)) | (_3551.w << 24u)) : as_type<float>(((_3598.x | (_3598.y << 8u)) | (_3598.z << 16u)) | (_3598.w << 24u));
                                }
                                else
                                {
                                    _10787 = (_3742.x < 0.0) ? as_type<float>(((_3702.x | (_3702.y << 8u)) | (_3702.z << 16u)) | (_3702.w << 24u)) : as_type<float>(((_3655.x | (_3655.y << 8u)) | (_3655.z << 16u)) | (_3655.w << 24u));
                                }
                                float2 _3780 = fast::max((abs(_3742) - _3736) + float2(_10787), float2(0.0));
                                _10788 = dot(_3780, _3780) <= (_10787 * _10787);
                                break;
                            } while(false);
                            if (!_10788)
                            {
                                _10811 = false;
                                _10800 = true;
                                break;
                            }
                        }
                        int2 _3815 = int2(_73.get_width(), _73.get_height());
                        int _3816 = _3815.x;
                        uint4 _3830 = uint4((_73.read(uint2(int2(spvSMod(_10784, _3816), _10784 / _3816)), 0) * 255.0) + float4(0.5));
                        _10784 = int(((_3830.x | (_3830.y << 8u)) | (_3830.z << 16u)) | (_3830.w << 24u));
                        continue;
                    }
                    else
                    {
                        _10811 = _10702;
                        _10800 = false;
                        break;
                    }
                }
                if (_10800)
                {
                    _10810 = _10811;
                    break;
                }
                _10810 = true;
                break;
            } while(false);
            if (_10810)
            {
                int2 _3886 = int2(_73.get_width(), _73.get_height());
                int _3887 = _3886.x;
                uint4 _3901 = uint4((_73.read(uint2(int2(spvSMod(_972, _3887), _972 / _3887)), 0) * 255.0) + float4(0.5));
                int _3852 = in.m_463 + 11;
                int2 _3933 = int2(_73.get_width(), _73.get_height());
                int _3934 = _3933.x;
                uint4 _3948 = uint4((_73.read(uint2(int2(spvSMod(_3852, _3934), _3852 / _3934)), 0) * 255.0) + float4(0.5));
                int _3838 = in.m_463 + 12;
                int2 _3990 = int2(_73.get_width(), _73.get_height());
                int _3991 = _3990.x;
                uint4 _4005 = uint4((_73.read(uint2(int2(spvSMod(_3838, _3991), _3838 / _3991)), 0) * 255.0) + float4(0.5));
                int _3956 = in.m_463 + 13;
                int2 _4037 = int2(_73.get_width(), _73.get_height());
                int _4038 = _4037.x;
                uint4 _4052 = uint4((_73.read(uint2(int2(spvSMod(_3956, _4038), _3956 / _4038)), 0) * 255.0) + float4(0.5));
                float4 _3844 = float4(as_type<float>(((_3901.x | (_3901.y << 8u)) | (_3901.z << 16u)) | (_3901.w << 24u)), as_type<float>(((_3948.x | (_3948.y << 8u)) | (_3948.z << 16u)) | (_3948.w << 24u)), as_type<float>(((_4005.x | (_4005.y << 8u)) | (_4005.z << 16u)) | (_4005.w << 24u)), as_type<float>(((_4052.x | (_4052.y << 8u)) | (_4052.z << 16u)) | (_4052.w << 24u)));
                int _995 = in.m_463 + 14;
                int2 _4108 = int2(_73.get_width(), _73.get_height());
                int _4109 = _4108.x;
                uint4 _4123 = uint4((_73.read(uint2(int2(spvSMod(_995, _4109), _995 / _4109)), 0) * 255.0) + float4(0.5));
                float _4082 = as_type<float>(((_4123.x | (_4123.y << 8u)) | (_4123.z << 16u)) | (_4123.w << 24u));
                int _4074 = in.m_463 + 15;
                int2 _4155 = int2(_73.get_width(), _73.get_height());
                int _4156 = _4155.x;
                uint4 _4170 = uint4((_73.read(uint2(int2(spvSMod(_4074, _4156), _4074 / _4156)), 0) * 255.0) + float4(0.5));
                float _4129 = as_type<float>(((_4170.x | (_4170.y << 8u)) | (_4170.z << 16u)) | (_4170.w << 24u));
                int _4060 = in.m_463 + 16;
                int2 _4212 = int2(_73.get_width(), _73.get_height());
                int _4213 = _4212.x;
                uint4 _4227 = uint4((_73.read(uint2(int2(spvSMod(_4060, _4213), _4060 / _4213)), 0) * 255.0) + float4(0.5));
                float _4186 = as_type<float>(((_4227.x | (_4227.y << 8u)) | (_4227.z << 16u)) | (_4227.w << 24u));
                int _4178 = in.m_463 + 17;
                int2 _4259 = int2(_73.get_width(), _73.get_height());
                int _4260 = _4259.x;
                uint4 _4274 = uint4((_73.read(uint2(int2(spvSMod(_4178, _4260), _4178 / _4260)), 0) * 255.0) + float4(0.5));
                float _4233 = as_type<float>(((_4274.x | (_4274.y << 8u)) | (_4274.z << 16u)) | (_4274.w << 24u));
                int _1000 = in.m_463 + 18;
                int2 _4306 = int2(_73.get_width(), _73.get_height());
                int _4307 = _4306.x;
                uint4 _4321 = uint4((_73.read(uint2(int2(spvSMod(_1000, _4307), _1000 / _4307)), 0) * 255.0) + float4(0.5));
                float _4280 = as_type<float>(((_4321.x | (_4321.y << 8u)) | (_4321.z << 16u)) | (_4321.w << 24u));
                if (_4280 > 0.0)
                {
                    float2 _4336 = (_3844.zw - _3844.xy) * 0.5;
                    float2 _4342 = _2077 - (_3844.xy + _4336);
                    float _10825;
                    if (_4342.y < 0.0)
                    {
                        _10825 = (_4342.x < 0.0) ? _4082 : _4129;
                    }
                    else
                    {
                        _10825 = (_4342.x < 0.0) ? _4233 : _4186;
                    }
                    float2 _4378 = (abs(_4342) - _4336) + float2(_10825);
                    float _4391 = (length(fast::max(_4378, float2(0.0))) + fast::min(fast::max(_4378.x, _4378.y), 0.0)) - _10825;
                    float _1019 = -_4280;
                    float4 _1023 = _3844 + float4(_4280, _4280, _1019, _1019);
                    float4 _1029 = fast::max(float4(_4082, _4129, _4186, _4233) - float4(_4280), float4(0.0));
                    float2 _4404 = _1023.xy;
                    float2 _4406 = (_1023.zw - _4404) * 0.5;
                    float2 _4412 = _2077 - (_4404 + _4406);
                    float _10828;
                    if (_4412.y < 0.0)
                    {
                        float _10827;
                        if (_4412.x < 0.0)
                        {
                            _10827 = _1029.x;
                        }
                        else
                        {
                            _10827 = _1029.y;
                        }
                        _10828 = _10827;
                    }
                    else
                    {
                        float _10826;
                        if (_4412.x < 0.0)
                        {
                            _10826 = _1029.w;
                        }
                        else
                        {
                            _10826 = _1029.z;
                        }
                        _10828 = _10826;
                    }
                    float2 _4448 = (abs(_4412) - _4406) + float2(_10828);
                    float _1037 = fwidth(_4391);
                    float _1039 = fast::max(_1037, 9.9999997473787516355514526367188e-05);
                    float _1052 = fast::clamp(0.5 - (_4391 / _1039), 0.0, 1.0) * (1.0 - fast::clamp(0.5 - (((length(fast::max(_4448, float2(0.0))) + fast::min(fast::max(_4448.x, _4448.y), 0.0)) - _10828) / _1039), 0.0, 1.0));
                    if (_1052 > 0.0)
                    {
                        int _1059 = in.m_463 + 2;
                        int2 _4487 = int2(_73.get_width(), _73.get_height());
                        int _4488 = _4487.x;
                        uint4 _4502 = uint4((_73.read(uint2(int2(spvSMod(_1059, _4488), _1059 / _4488)), 0) * 255.0) + float4(0.5));
                        int _1062 = int(((_4502.x | (_4502.y << 8u)) | (_4502.z << 16u)) | (_4502.w << 24u));
                        float4 _10840;
                        do
                        {
                            int2 _4704 = int2(_73.get_width(), _73.get_height());
                            int _4705 = _4704.x;
                            uint4 _4719 = uint4((_73.read(uint2(int2(spvSMod(_1062, _4705), _1062 / _4705)), 0) * 255.0) + float4(0.5));
                            int _4534 = int(((_4719.x | (_4719.y << 8u)) | (_4719.z << 16u)) | (_4719.w << 24u));
                            if (_4534 == 0)
                            {
                                int _4539 = _1062 + 1;
                                int2 _4733 = int2(_73.get_width(), _73.get_height());
                                int _4734 = _4733.x;
                                _10840 = float4(uint4((_73.read(uint2(int2(spvSMod(_4539, _4734), _4539 / _4734)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                                break;
                            }
                            int _4544 = _1062 + 1;
                            int2 _4790 = int2(_73.get_width(), _73.get_height());
                            int _4791 = _4790.x;
                            uint4 _4805 = uint4((_73.read(uint2(int2(spvSMod(_4544, _4791), _4544 / _4791)), 0) * 255.0) + float4(0.5));
                            int _4756 = _1062 + 2;
                            int2 _4837 = int2(_73.get_width(), _73.get_height());
                            int _4838 = _4837.x;
                            uint4 _4852 = uint4((_73.read(uint2(int2(spvSMod(_4756, _4838), _4756 / _4838)), 0) * 255.0) + float4(0.5));
                            float2 _4546 = in.m_292 - float2(as_type<float>(((_4805.x | (_4805.y << 8u)) | (_4805.z << 16u)) | (_4805.w << 24u)), as_type<float>(((_4852.x | (_4852.y << 8u)) | (_4852.z << 16u)) | (_4852.w << 24u)));
                            int _4548 = _1062 + 3;
                            int2 _4894 = int2(_73.get_width(), _73.get_height());
                            int _4895 = _4894.x;
                            uint4 _4909 = uint4((_73.read(uint2(int2(spvSMod(_4548, _4895), _4548 / _4895)), 0) * 255.0) + float4(0.5));
                            float _4868 = as_type<float>(((_4909.x | (_4909.y << 8u)) | (_4909.z << 16u)) | (_4909.w << 24u));
                            int _4860 = _1062 + 4;
                            int2 _4941 = int2(_73.get_width(), _73.get_height());
                            int _4942 = _4941.x;
                            uint4 _4956 = uint4((_73.read(uint2(int2(spvSMod(_4860, _4942), _4860 / _4942)), 0) * 255.0) + float4(0.5));
                            float _10829;
                            if (_4534 == 1)
                            {
                                _10829 = dot(_4546, float2(_4868, as_type<float>(((_4956.x | (_4956.y << 8u)) | (_4956.z << 16u)) | (_4956.w << 24u))));
                            }
                            else
                            {
                                float _10830;
                                if (_4534 == 2)
                                {
                                    _10830 = length(_4546) * _4868;
                                }
                                else
                                {
                                    _10830 = fract(((precise::atan2(_4546.y, _4546.x) * 0.15915493667125701904296875) + 0.5) - _4868);
                                }
                                _10829 = _10830;
                            }
                            int _4580 = _1062 + 5;
                            int2 _4982 = int2(_73.get_width(), _73.get_height());
                            int _4983 = _4982.x;
                            uint4 _4997 = uint4((_73.read(uint2(int2(spvSMod(_4580, _4983), _4580 / _4983)), 0) * 255.0) + float4(0.5));
                            int _4582 = int(((_4997.x | (_4997.y << 8u)) | (_4997.z << 16u)) | (_4997.w << 24u));
                            float _10831;
                            if (_4582 == 1)
                            {
                                _10831 = fract(_10829);
                            }
                            else
                            {
                                _10831 = _10829;
                            }
                            float _10832;
                            if (_4582 == 2)
                            {
                                _10832 = 1.0 - abs(mod(_10831, 2.0) - 1.0);
                            }
                            else
                            {
                                _10832 = _10831;
                            }
                            int _4599 = _1062 + 6;
                            int2 _5023 = int2(_73.get_width(), _73.get_height());
                            int _5024 = _5023.x;
                            uint4 _5038 = uint4((_73.read(uint2(int2(spvSMod(_4599, _5024), _4599 / _5024)), 0) * 255.0) + float4(0.5));
                            int _4601 = int(((_5038.x | (_5038.y << 8u)) | (_5038.z << 16u)) | (_5038.w << 24u));
                            int _4603 = _1062 + 7;
                            if (_4601 == 0)
                            {
                                _10840 = float4(0.0);
                                break;
                            }
                            if ((_4601 == 1) || (_10832 <= 0.0))
                            {
                                int _4615 = _1062 + 8;
                                int2 _5052 = int2(_73.get_width(), _73.get_height());
                                int _5053 = _5052.x;
                                _10840 = float4(uint4((_73.read(uint2(int2(spvSMod(_4615, _5053), _4615 / _5053)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                                break;
                            }
                            if (_10832 >= 1.0)
                            {
                                int _4625 = (_4603 + (2 * _4601)) - 1;
                                int2 _5081 = int2(_73.get_width(), _73.get_height());
                                int _5082 = _5081.x;
                                _10840 = float4(uint4((_73.read(uint2(int2(spvSMod(_4625, _5082), _4625 / _5082)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                                break;
                            }
                            int _10835;
                            _10835 = _4603;
                            int _10833 = 1;
                            for (;;)
                            {
                                bool _4633 = _10833 < (_4601 - 1);
                                bool _4641;
                                if (_4633)
                                {
                                    int _4637 = _10835 + 2;
                                    int2 _5128 = int2(_73.get_width(), _73.get_height());
                                    int _5129 = _5128.x;
                                    uint4 _5143 = uint4((_73.read(uint2(int2(spvSMod(_4637, _5129), _4637 / _5129)), 0) * 255.0) + float4(0.5));
                                    _4641 = _10832 > as_type<float>(((_5143.x | (_5143.y << 8u)) | (_5143.z << 16u)) | (_5143.w << 24u));
                                }
                                else
                                {
                                    _4641 = _4633;
                                }
                                if (_4641)
                                {
                                    _10835 += 2;
                                    _10833++;
                                    continue;
                                }
                                else
                                {
                                    break;
                                }
                            }
                            int2 _5175 = int2(_73.get_width(), _73.get_height());
                            int _5176 = _5175.x;
                            uint4 _5190 = uint4((_73.read(uint2(int2(spvSMod(_10835, _5176), _10835 / _5176)), 0) * 255.0) + float4(0.5));
                            float _5149 = as_type<float>(((_5190.x | (_5190.y << 8u)) | (_5190.z << 16u)) | (_5190.w << 24u));
                            int _4652 = _10835 + 2;
                            int2 _5222 = int2(_73.get_width(), _73.get_height());
                            int _5223 = _5222.x;
                            uint4 _5237 = uint4((_73.read(uint2(int2(spvSMod(_4652, _5223), _4652 / _5223)), 0) * 255.0) + float4(0.5));
                            float _5196 = as_type<float>(((_5237.x | (_5237.y << 8u)) | (_5237.z << 16u)) | (_5237.w << 24u));
                            int _4655 = _10835 + 1;
                            int2 _5251 = int2(_73.get_width(), _73.get_height());
                            int _5252 = _5251.x;
                            int _4658 = _10835 + 3;
                            int2 _5280 = int2(_73.get_width(), _73.get_height());
                            int _5281 = _5280.x;
                            float _10838;
                            if (_5196 > _5149)
                            {
                                _10838 = fast::clamp((_10832 - _5149) / (_5196 - _5149), 0.0, 1.0);
                            }
                            else
                            {
                                _10838 = 0.0;
                            }
                            _10840 = mix(float4(uint4((_73.read(uint2(int2(spvSMod(_4655, _5252), _4655 / _5252)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_73.read(uint2(int2(spvSMod(_4658, _5281), _4658 / _5281)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_10838));
                            break;
                        } while(false);
                        int _1071 = in.m_463 + 3;
                        int2 _5327 = int2(_73.get_width(), _73.get_height());
                        int _5328 = _5327.x;
                        uint4 _5342 = uint4((_73.read(uint2(int2(spvSMod(_1071, _5328), _1071 / _5328)), 0) * 255.0) + float4(0.5));
                        out.m_966 = float4(_10840.xyz, (_10840.w * as_type<float>(((_5342.x | (_5342.y << 8u)) | (_5342.z << 16u)) | (_5342.w << 24u))) * _1052);
                        break;
                    }
                }
            }
            discard_fragment();
        }
        float _10645;
        _10645 = 0.0;
        bool _10696;
        float _10844;
        bool _10699;
        for (int _10644 = 0; _10644 < 4; _10699 = _10696, _10645 = _10844, _10644++)
        {
            float2 _1106 = in.m_292 + ((float2(float(_10644 & 1), float(_10644 >> 1)) * 0.5) - float2(0.25));
            bool _10725;
            do
            {
                do
                {
                    int _5557 = in.m_463 + 1;
                    int2 _5706 = int2(_73.get_width(), _73.get_height());
                    int _5707 = _5706.x;
                    uint4 _5721 = uint4((_73.read(uint2(int2(spvSMod(_5557, _5707), _5557 / _5707)), 0) * 255.0) + float4(0.5));
                    int _5559 = int(((_5721.x | (_5721.y << 8u)) | (_5721.z << 16u)) | (_5721.w << 24u));
                    bool _10686;
                    bool _10697;
                    int _10670 = _5559;
                    for (;;)
                    {
                        if (_10670 != 0)
                        {
                            int _5566 = _10670 + 2;
                            int2 _5784 = int2(_73.get_width(), _73.get_height());
                            int _5785 = _5784.x;
                            uint4 _5799 = uint4((_73.read(uint2(int2(spvSMod(_5566, _5785), _5566 / _5785)), 0) * 255.0) + float4(0.5));
                            int _5750 = _10670 + 3;
                            int2 _5831 = int2(_73.get_width(), _73.get_height());
                            int _5832 = _5831.x;
                            uint4 _5846 = uint4((_73.read(uint2(int2(spvSMod(_5750, _5832), _5750 / _5832)), 0) * 255.0) + float4(0.5));
                            int _5733 = _10670 + 4;
                            int2 _5888 = int2(_73.get_width(), _73.get_height());
                            int _5889 = _5888.x;
                            uint4 _5903 = uint4((_73.read(uint2(int2(spvSMod(_5733, _5889), _5733 / _5889)), 0) * 255.0) + float4(0.5));
                            int _5854 = _10670 + 5;
                            int2 _5935 = int2(_73.get_width(), _73.get_height());
                            int _5936 = _5935.x;
                            uint4 _5950 = uint4((_73.read(uint2(int2(spvSMod(_5854, _5936), _5854 / _5936)), 0) * 255.0) + float4(0.5));
                            int _5740 = _10670 + 6;
                            int2 _5992 = int2(_73.get_width(), _73.get_height());
                            int _5993 = _5992.x;
                            uint4 _6007 = uint4((_73.read(uint2(int2(spvSMod(_5740, _5993), _5740 / _5993)), 0) * 255.0) + float4(0.5));
                            int _5958 = _10670 + 7;
                            int2 _6039 = int2(_73.get_width(), _73.get_height());
                            int _6040 = _6039.x;
                            uint4 _6054 = uint4((_73.read(uint2(int2(spvSMod(_5958, _6040), _5958 / _6040)), 0) * 255.0) + float4(0.5));
                            float2 _5742 = ((float2(as_type<float>(((_5799.x | (_5799.y << 8u)) | (_5799.z << 16u)) | (_5799.w << 24u)), as_type<float>(((_5846.x | (_5846.y << 8u)) | (_5846.z << 16u)) | (_5846.w << 24u))) * _1106.x) + (float2(as_type<float>(((_5903.x | (_5903.y << 8u)) | (_5903.z << 16u)) | (_5903.w << 24u)), as_type<float>(((_5950.x | (_5950.y << 8u)) | (_5950.z << 16u)) | (_5950.w << 24u))) * _1106.y)) + float2(as_type<float>(((_6007.x | (_6007.y << 8u)) | (_6007.z << 16u)) | (_6007.w << 24u)), as_type<float>(((_6054.x | (_6054.y << 8u)) | (_6054.z << 16u)) | (_6054.w << 24u)));
                            int _5570 = _10670 + 1;
                            int2 _6080 = int2(_73.get_width(), _73.get_height());
                            int _6081 = _6080.x;
                            uint4 _6095 = uint4((_73.read(uint2(int2(spvSMod(_5570, _6081), _5570 / _6081)), 0) * 255.0) + float4(0.5));
                            if (int(((_6095.x | (_6095.y << 8u)) | (_6095.z << 16u)) | (_6095.w << 24u)) == 1)
                            {
                                int _5576 = _10670 + 9;
                                int2 _6121 = int2(_73.get_width(), _73.get_height());
                                int _6122 = _6121.x;
                                uint4 _6136 = uint4((_73.read(uint2(int2(spvSMod(_5576, _6122), _5576 / _6122)), 0) * 255.0) + float4(0.5));
                                int _5578 = int(((_6136.x | (_6136.y << 8u)) | (_6136.z << 16u)) | (_6136.w << 24u));
                                int _5580 = _10670 + 10;
                                int _10677;
                                _10677 = 0;
                                int _10847;
                                for (int _10675 = _5580; _10675 < (_5580 + (_5578 * 4)); _10677 = _10847, _10675 += 4)
                                {
                                    int2 _6192 = int2(_73.get_width(), _73.get_height());
                                    int _6193 = _6192.x;
                                    uint4 _6207 = uint4((_73.read(uint2(int2(spvSMod(_10675, _6193), _10675 / _6193)), 0) * 255.0) + float4(0.5));
                                    float _6166 = as_type<float>(((_6207.x | (_6207.y << 8u)) | (_6207.z << 16u)) | (_6207.w << 24u));
                                    int _6158 = _10675 + 1;
                                    int2 _6239 = int2(_73.get_width(), _73.get_height());
                                    int _6240 = _6239.x;
                                    uint4 _6254 = uint4((_73.read(uint2(int2(spvSMod(_6158, _6240), _6158 / _6240)), 0) * 255.0) + float4(0.5));
                                    float _6213 = as_type<float>(((_6254.x | (_6254.y << 8u)) | (_6254.z << 16u)) | (_6254.w << 24u));
                                    int _6144 = _10675 + 2;
                                    int2 _6296 = int2(_73.get_width(), _73.get_height());
                                    int _6297 = _6296.x;
                                    uint4 _6311 = uint4((_73.read(uint2(int2(spvSMod(_6144, _6297), _6144 / _6297)), 0) * 255.0) + float4(0.5));
                                    int _6262 = _10675 + 3;
                                    int2 _6343 = int2(_73.get_width(), _73.get_height());
                                    int _6344 = _6343.x;
                                    uint4 _6358 = uint4((_73.read(uint2(int2(spvSMod(_6262, _6344), _6262 / _6344)), 0) * 255.0) + float4(0.5));
                                    float _6317 = as_type<float>(((_6358.x | (_6358.y << 8u)) | (_6358.z << 16u)) | (_6358.w << 24u));
                                    bool _5603 = (_6213 <= _5742.y) != (_6317 <= _5742.y);
                                    bool _5629;
                                    if (_5603)
                                    {
                                        _5629 = (_6166 + (((_5742.y - _6213) * (as_type<float>(((_6311.x | (_6311.y << 8u)) | (_6311.z << 16u)) | (_6311.w << 24u)) - _6166)) / (_6317 - _6213))) > _5742.x;
                                    }
                                    else
                                    {
                                        _5629 = _5603;
                                    }
                                    if (_5629)
                                    {
                                        _10847 = _10677 + ((_6317 > _6213) ? 1 : (-1));
                                    }
                                    else
                                    {
                                        _10847 = _10677;
                                    }
                                }
                                int _5645 = _10670 + 8;
                                int2 _6384 = int2(_73.get_width(), _73.get_height());
                                int _6385 = _6384.x;
                                uint4 _6399 = uint4((_73.read(uint2(int2(spvSMod(_5645, _6385), _5645 / _6385)), 0) * 255.0) + float4(0.5));
                                bool _10678;
                                if ((((_6399.x | (_6399.y << 8u)) | (_6399.z << 16u)) | (_6399.w << 24u)) == 0u)
                                {
                                    _10678 = _10677 == 0;
                                }
                                else
                                {
                                    _10678 = (_10677 & 1) == 0;
                                }
                                if (_10678)
                                {
                                    _10697 = false;
                                    _10686 = true;
                                    break;
                                }
                            }
                            else
                            {
                                int _5661 = _10670 + 8;
                                int2 _6455 = int2(_73.get_width(), _73.get_height());
                                int _6456 = _6455.x;
                                uint4 _6470 = uint4((_73.read(uint2(int2(spvSMod(_5661, _6456), _5661 / _6456)), 0) * 255.0) + float4(0.5));
                                int _6421 = _10670 + 9;
                                int2 _6502 = int2(_73.get_width(), _73.get_height());
                                int _6503 = _6502.x;
                                uint4 _6517 = uint4((_73.read(uint2(int2(spvSMod(_6421, _6503), _6421 / _6503)), 0) * 255.0) + float4(0.5));
                                int _6407 = _10670 + 10;
                                int2 _6559 = int2(_73.get_width(), _73.get_height());
                                int _6560 = _6559.x;
                                uint4 _6574 = uint4((_73.read(uint2(int2(spvSMod(_6407, _6560), _6407 / _6560)), 0) * 255.0) + float4(0.5));
                                int _6525 = _10670 + 11;
                                int2 _6606 = int2(_73.get_width(), _73.get_height());
                                int _6607 = _6606.x;
                                uint4 _6621 = uint4((_73.read(uint2(int2(spvSMod(_6525, _6607), _6525 / _6607)), 0) * 255.0) + float4(0.5));
                                float4 _6413 = float4(as_type<float>(((_6470.x | (_6470.y << 8u)) | (_6470.z << 16u)) | (_6470.w << 24u)), as_type<float>(((_6517.x | (_6517.y << 8u)) | (_6517.z << 16u)) | (_6517.w << 24u)), as_type<float>(((_6574.x | (_6574.y << 8u)) | (_6574.z << 16u)) | (_6574.w << 24u)), as_type<float>(((_6621.x | (_6621.y << 8u)) | (_6621.z << 16u)) | (_6621.w << 24u)));
                                int _5664 = _10670 + 12;
                                int2 _6677 = int2(_73.get_width(), _73.get_height());
                                int _6678 = _6677.x;
                                uint4 _6692 = uint4((_73.read(uint2(int2(spvSMod(_5664, _6678), _5664 / _6678)), 0) * 255.0) + float4(0.5));
                                int _6643 = _10670 + 13;
                                int2 _6724 = int2(_73.get_width(), _73.get_height());
                                int _6725 = _6724.x;
                                uint4 _6739 = uint4((_73.read(uint2(int2(spvSMod(_6643, _6725), _6643 / _6725)), 0) * 255.0) + float4(0.5));
                                int _6629 = _10670 + 14;
                                int2 _6781 = int2(_73.get_width(), _73.get_height());
                                int _6782 = _6781.x;
                                uint4 _6796 = uint4((_73.read(uint2(int2(spvSMod(_6629, _6782), _6629 / _6782)), 0) * 255.0) + float4(0.5));
                                int _6747 = _10670 + 15;
                                int2 _6828 = int2(_73.get_width(), _73.get_height());
                                int _6829 = _6828.x;
                                uint4 _6843 = uint4((_73.read(uint2(int2(spvSMod(_6747, _6829), _6747 / _6829)), 0) * 255.0) + float4(0.5));
                                bool _10674;
                                do
                                {
                                    bool _6860 = any(_5742 < _6413.xy);
                                    bool _6869;
                                    if (!_6860)
                                    {
                                        _6869 = any(_5742 >= _6413.zw);
                                    }
                                    else
                                    {
                                        _6869 = _6860;
                                    }
                                    if (_6869)
                                    {
                                        _10674 = false;
                                        break;
                                    }
                                    float2 _6877 = (_6413.zw - _6413.xy) * 0.5;
                                    float2 _6883 = _5742 - (_6413.xy + _6877);
                                    float _10673;
                                    if (_6883.y < 0.0)
                                    {
                                        _10673 = (_6883.x < 0.0) ? as_type<float>(((_6692.x | (_6692.y << 8u)) | (_6692.z << 16u)) | (_6692.w << 24u)) : as_type<float>(((_6739.x | (_6739.y << 8u)) | (_6739.z << 16u)) | (_6739.w << 24u));
                                    }
                                    else
                                    {
                                        _10673 = (_6883.x < 0.0) ? as_type<float>(((_6843.x | (_6843.y << 8u)) | (_6843.z << 16u)) | (_6843.w << 24u)) : as_type<float>(((_6796.x | (_6796.y << 8u)) | (_6796.z << 16u)) | (_6796.w << 24u));
                                    }
                                    float2 _6921 = fast::max((abs(_6883) - _6877) + float2(_10673), float2(0.0));
                                    _10674 = dot(_6921, _6921) <= (_10673 * _10673);
                                    break;
                                } while(false);
                                if (!_10674)
                                {
                                    _10697 = false;
                                    _10686 = true;
                                    break;
                                }
                            }
                            int2 _6956 = int2(_73.get_width(), _73.get_height());
                            int _6957 = _6956.x;
                            uint4 _6971 = uint4((_73.read(uint2(int2(spvSMod(_10670, _6957), _10670 / _6957)), 0) * 255.0) + float4(0.5));
                            _10670 = int(((_6971.x | (_6971.y << 8u)) | (_6971.z << 16u)) | (_6971.w << 24u));
                            continue;
                        }
                        else
                        {
                            _10697 = _10699;
                            _10686 = false;
                            break;
                        }
                    }
                    if (_10686)
                    {
                        _10696 = _10697;
                        break;
                    }
                    _10696 = true;
                    break;
                } while(false);
                if (!_10696)
                {
                    _10725 = false;
                    break;
                }
                int _5378 = in.m_463 + 4;
                int2 _7034 = int2(_73.get_width(), _73.get_height());
                int _7035 = _7034.x;
                uint4 _7049 = uint4((_73.read(uint2(int2(spvSMod(_5378, _7035), _5378 / _7035)), 0) * 255.0) + float4(0.5));
                int _7000 = in.m_463 + 5;
                int2 _7081 = int2(_73.get_width(), _73.get_height());
                int _7082 = _7081.x;
                uint4 _7096 = uint4((_73.read(uint2(int2(spvSMod(_7000, _7082), _7000 / _7082)), 0) * 255.0) + float4(0.5));
                int _6983 = in.m_463 + 6;
                int2 _7138 = int2(_73.get_width(), _73.get_height());
                int _7139 = _7138.x;
                uint4 _7153 = uint4((_73.read(uint2(int2(spvSMod(_6983, _7139), _6983 / _7139)), 0) * 255.0) + float4(0.5));
                int _7104 = in.m_463 + 7;
                int2 _7185 = int2(_73.get_width(), _73.get_height());
                int _7186 = _7185.x;
                uint4 _7200 = uint4((_73.read(uint2(int2(spvSMod(_7104, _7186), _7104 / _7186)), 0) * 255.0) + float4(0.5));
                int _6990 = in.m_463 + 8;
                int2 _7242 = int2(_73.get_width(), _73.get_height());
                int _7243 = _7242.x;
                uint4 _7257 = uint4((_73.read(uint2(int2(spvSMod(_6990, _7243), _6990 / _7243)), 0) * 255.0) + float4(0.5));
                int _7208 = in.m_463 + 9;
                int2 _7289 = int2(_73.get_width(), _73.get_height());
                int _7290 = _7289.x;
                uint4 _7304 = uint4((_73.read(uint2(int2(spvSMod(_7208, _7290), _7208 / _7290)), 0) * 255.0) + float4(0.5));
                float2 _6992 = ((float2(as_type<float>(((_7049.x | (_7049.y << 8u)) | (_7049.z << 16u)) | (_7049.w << 24u)), as_type<float>(((_7096.x | (_7096.y << 8u)) | (_7096.z << 16u)) | (_7096.w << 24u))) * _1106.x) + (float2(as_type<float>(((_7153.x | (_7153.y << 8u)) | (_7153.z << 16u)) | (_7153.w << 24u)), as_type<float>(((_7200.x | (_7200.y << 8u)) | (_7200.z << 16u)) | (_7200.w << 24u))) * _1106.y)) + float2(as_type<float>(((_7257.x | (_7257.y << 8u)) | (_7257.z << 16u)) | (_7257.w << 24u)), as_type<float>(((_7304.x | (_7304.y << 8u)) | (_7304.z << 16u)) | (_7304.w << 24u)));
                int2 _7360 = int2(_73.get_width(), _73.get_height());
                int _7361 = _7360.x;
                uint4 _7375 = uint4((_73.read(uint2(int2(spvSMod(_972, _7361), _972 / _7361)), 0) * 255.0) + float4(0.5));
                int _7326 = in.m_463 + 11;
                int2 _7407 = int2(_73.get_width(), _73.get_height());
                int _7408 = _7407.x;
                uint4 _7422 = uint4((_73.read(uint2(int2(spvSMod(_7326, _7408), _7326 / _7408)), 0) * 255.0) + float4(0.5));
                int _7312 = in.m_463 + 12;
                int2 _7464 = int2(_73.get_width(), _73.get_height());
                int _7465 = _7464.x;
                uint4 _7479 = uint4((_73.read(uint2(int2(spvSMod(_7312, _7465), _7312 / _7465)), 0) * 255.0) + float4(0.5));
                int _7430 = in.m_463 + 13;
                int2 _7511 = int2(_73.get_width(), _73.get_height());
                int _7512 = _7511.x;
                uint4 _7526 = uint4((_73.read(uint2(int2(spvSMod(_7430, _7512), _7430 / _7512)), 0) * 255.0) + float4(0.5));
                float4 _7318 = float4(as_type<float>(((_7375.x | (_7375.y << 8u)) | (_7375.z << 16u)) | (_7375.w << 24u)), as_type<float>(((_7422.x | (_7422.y << 8u)) | (_7422.z << 16u)) | (_7422.w << 24u)), as_type<float>(((_7479.x | (_7479.y << 8u)) | (_7479.z << 16u)) | (_7479.w << 24u)), as_type<float>(((_7526.x | (_7526.y << 8u)) | (_7526.z << 16u)) | (_7526.w << 24u)));
                if (_877 == 3)
                {
                    int _5387 = in.m_463 + 16;
                    int _5389 = in.m_463 + 14;
                    int2 _7552 = int2(_73.get_width(), _73.get_height());
                    int _7553 = _7552.x;
                    uint4 _7567 = uint4((_73.read(uint2(int2(spvSMod(_5389, _7553), _5389 / _7553)), 0) * 255.0) + float4(0.5));
                    int _5393 = _5387 + (int(((_7567.x | (_7567.y << 8u)) | (_7567.z << 16u)) | (_7567.w << 24u)) * 4);
                    int _10720;
                    _10720 = 0;
                    int _10869;
                    for (int _10719 = _5387; _10719 < _5393; _10720 = _10869, _10719 += 4)
                    {
                        int2 _7623 = int2(_73.get_width(), _73.get_height());
                        int _7624 = _7623.x;
                        uint4 _7638 = uint4((_73.read(uint2(int2(spvSMod(_10719, _7624), _10719 / _7624)), 0) * 255.0) + float4(0.5));
                        float _7597 = as_type<float>(((_7638.x | (_7638.y << 8u)) | (_7638.z << 16u)) | (_7638.w << 24u));
                        int _7589 = _10719 + 1;
                        int2 _7670 = int2(_73.get_width(), _73.get_height());
                        int _7671 = _7670.x;
                        uint4 _7685 = uint4((_73.read(uint2(int2(spvSMod(_7589, _7671), _7589 / _7671)), 0) * 255.0) + float4(0.5));
                        float _7644 = as_type<float>(((_7685.x | (_7685.y << 8u)) | (_7685.z << 16u)) | (_7685.w << 24u));
                        int _7575 = _10719 + 2;
                        int2 _7727 = int2(_73.get_width(), _73.get_height());
                        int _7728 = _7727.x;
                        uint4 _7742 = uint4((_73.read(uint2(int2(spvSMod(_7575, _7728), _7575 / _7728)), 0) * 255.0) + float4(0.5));
                        int _7693 = _10719 + 3;
                        int2 _7774 = int2(_73.get_width(), _73.get_height());
                        int _7775 = _7774.x;
                        uint4 _7789 = uint4((_73.read(uint2(int2(spvSMod(_7693, _7775), _7693 / _7775)), 0) * 255.0) + float4(0.5));
                        float _7748 = as_type<float>(((_7789.x | (_7789.y << 8u)) | (_7789.z << 16u)) | (_7789.w << 24u));
                        bool _5414 = (_7644 <= _6992.y) != (_7748 <= _6992.y);
                        bool _5440;
                        if (_5414)
                        {
                            _5440 = (_7597 + (((_6992.y - _7644) * (as_type<float>(((_7742.x | (_7742.y << 8u)) | (_7742.z << 16u)) | (_7742.w << 24u)) - _7597)) / (_7748 - _7644))) > _6992.x;
                        }
                        else
                        {
                            _5440 = _5414;
                        }
                        if (_5440)
                        {
                            _10869 = _10720 + ((_7748 > _7644) ? 1 : (-1));
                        }
                        else
                        {
                            _10869 = _10720;
                        }
                    }
                    int _5456 = in.m_463 + 15;
                    int2 _7815 = int2(_73.get_width(), _73.get_height());
                    int _7816 = _7815.x;
                    uint4 _7830 = uint4((_73.read(uint2(int2(spvSMod(_5456, _7816), _5456 / _7816)), 0) * 255.0) + float4(0.5));
                    bool _10721;
                    if ((((_7830.x | (_7830.y << 8u)) | (_7830.z << 16u)) | (_7830.w << 24u)) == 0u)
                    {
                        _10721 = _10720 != 0;
                    }
                    else
                    {
                        _10721 = (_10720 & 1) != 0;
                    }
                    _10725 = _10721;
                    break;
                }
                if ((((_877 == 4) || (_877 == 5)) || (_877 == 6)) || _879)
                {
                    bool _5485 = all(_6992 >= _7318.xy);
                    bool _5493;
                    if (_5485)
                    {
                        _5493 = all(_6992 < _7318.zw);
                    }
                    else
                    {
                        _5493 = _5485;
                    }
                    _10725 = _5493;
                    break;
                }
                int _5496 = in.m_463 + 14;
                int2 _7886 = int2(_73.get_width(), _73.get_height());
                int _7887 = _7886.x;
                uint4 _7901 = uint4((_73.read(uint2(int2(spvSMod(_5496, _7887), _5496 / _7887)), 0) * 255.0) + float4(0.5));
                float _7860 = as_type<float>(((_7901.x | (_7901.y << 8u)) | (_7901.z << 16u)) | (_7901.w << 24u));
                int _7852 = in.m_463 + 15;
                int2 _7933 = int2(_73.get_width(), _73.get_height());
                int _7934 = _7933.x;
                uint4 _7948 = uint4((_73.read(uint2(int2(spvSMod(_7852, _7934), _7852 / _7934)), 0) * 255.0) + float4(0.5));
                float _7907 = as_type<float>(((_7948.x | (_7948.y << 8u)) | (_7948.z << 16u)) | (_7948.w << 24u));
                int _7838 = in.m_463 + 16;
                int2 _7990 = int2(_73.get_width(), _73.get_height());
                int _7991 = _7990.x;
                uint4 _8005 = uint4((_73.read(uint2(int2(spvSMod(_7838, _7991), _7838 / _7991)), 0) * 255.0) + float4(0.5));
                float _7964 = as_type<float>(((_8005.x | (_8005.y << 8u)) | (_8005.z << 16u)) | (_8005.w << 24u));
                int _7956 = in.m_463 + 17;
                int2 _8037 = int2(_73.get_width(), _73.get_height());
                int _8038 = _8037.x;
                uint4 _8052 = uint4((_73.read(uint2(int2(spvSMod(_7956, _8038), _7956 / _8038)), 0) * 255.0) + float4(0.5));
                float _8011 = as_type<float>(((_8052.x | (_8052.y << 8u)) | (_8052.z << 16u)) | (_8052.w << 24u));
                bool _10714;
                do
                {
                    bool _8069 = any(_6992 < _7318.xy);
                    bool _8078;
                    if (!_8069)
                    {
                        _8078 = any(_6992 >= _7318.zw);
                    }
                    else
                    {
                        _8078 = _8069;
                    }
                    if (_8078)
                    {
                        _10714 = false;
                        break;
                    }
                    float2 _8086 = (_7318.zw - _7318.xy) * 0.5;
                    float2 _8092 = _6992 - (_7318.xy + _8086);
                    float _10713;
                    if (_8092.y < 0.0)
                    {
                        _10713 = (_8092.x < 0.0) ? _7860 : _7907;
                    }
                    else
                    {
                        _10713 = (_8092.x < 0.0) ? _8011 : _7964;
                    }
                    float2 _8130 = fast::max((abs(_8092) - _8086) + float2(_10713), float2(0.0));
                    _10714 = dot(_8130, _8130) <= (_10713 * _10713);
                    break;
                } while(false);
                if (!_10714)
                {
                    _10725 = false;
                    break;
                }
                if (_877 != 2)
                {
                    _10725 = true;
                    break;
                }
                int _5510 = in.m_463 + 18;
                int2 _8171 = int2(_73.get_width(), _73.get_height());
                int _8172 = _8171.x;
                uint4 _8186 = uint4((_73.read(uint2(int2(spvSMod(_5510, _8172), _5510 / _8172)), 0) * 255.0) + float4(0.5));
                float _8145 = as_type<float>(((_8186.x | (_8186.y << 8u)) | (_8186.z << 16u)) | (_8186.w << 24u));
                float _5515 = -_8145;
                float4 _5519 = _7318 + float4(_8145, _8145, _5515, _5515);
                float4 _5525 = fast::max(float4(_7860, _7907, _7964, _8011) - float4(_8145), float4(0.0));
                bool _10718;
                do
                {
                    float2 _8201 = _5519.xy;
                    bool _8203 = any(_6992 < _8201);
                    bool _8212;
                    if (!_8203)
                    {
                        _8212 = any(_6992 >= _5519.zw);
                    }
                    else
                    {
                        _8212 = _8203;
                    }
                    if (_8212)
                    {
                        _10718 = false;
                        break;
                    }
                    float2 _8220 = (_5519.zw - _8201) * 0.5;
                    float2 _8226 = _6992 - (_8201 + _8220);
                    float _10717;
                    if (_8226.y < 0.0)
                    {
                        float _10716;
                        if (_8226.x < 0.0)
                        {
                            _10716 = _5525.x;
                        }
                        else
                        {
                            _10716 = _5525.y;
                        }
                        _10717 = _10716;
                    }
                    else
                    {
                        float _10715;
                        if (_8226.x < 0.0)
                        {
                            _10715 = _5525.w;
                        }
                        else
                        {
                            _10715 = _5525.z;
                        }
                        _10717 = _10715;
                    }
                    float2 _8264 = fast::max((abs(_8226) - _8220) + float2(_10717), float2(0.0));
                    _10718 = dot(_8264, _8264) <= (_10717 * _10717);
                    break;
                } while(false);
                _10725 = !_10718;
                break;
            } while(false);
            if (_10725)
            {
                _10844 = _10645 + 0.25;
            }
            else
            {
                _10844 = _10645;
            }
        }
        if (_10645 == 0.0)
        {
            discard_fragment();
        }
        int _1126 = in.m_463 + 2;
        int2 _8299 = int2(_73.get_width(), _73.get_height());
        int _8300 = _8299.x;
        uint4 _8314 = uint4((_73.read(uint2(int2(spvSMod(_1126, _8300), _1126 / _8300)), 0) * 255.0) + float4(0.5));
        int _1129 = int(((_8314.x | (_8314.y << 8u)) | (_8314.z << 16u)) | (_8314.w << 24u));
        float4 _10657;
        do
        {
            int2 _8516 = int2(_73.get_width(), _73.get_height());
            int _8517 = _8516.x;
            uint4 _8531 = uint4((_73.read(uint2(int2(spvSMod(_1129, _8517), _1129 / _8517)), 0) * 255.0) + float4(0.5));
            int _8346 = int(((_8531.x | (_8531.y << 8u)) | (_8531.z << 16u)) | (_8531.w << 24u));
            if (_8346 == 0)
            {
                int _8351 = _1129 + 1;
                int2 _8545 = int2(_73.get_width(), _73.get_height());
                int _8546 = _8545.x;
                _10657 = float4(uint4((_73.read(uint2(int2(spvSMod(_8351, _8546), _8351 / _8546)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            int _8356 = _1129 + 1;
            int2 _8602 = int2(_73.get_width(), _73.get_height());
            int _8603 = _8602.x;
            uint4 _8617 = uint4((_73.read(uint2(int2(spvSMod(_8356, _8603), _8356 / _8603)), 0) * 255.0) + float4(0.5));
            int _8568 = _1129 + 2;
            int2 _8649 = int2(_73.get_width(), _73.get_height());
            int _8650 = _8649.x;
            uint4 _8664 = uint4((_73.read(uint2(int2(spvSMod(_8568, _8650), _8568 / _8650)), 0) * 255.0) + float4(0.5));
            float2 _8358 = in.m_292 - float2(as_type<float>(((_8617.x | (_8617.y << 8u)) | (_8617.z << 16u)) | (_8617.w << 24u)), as_type<float>(((_8664.x | (_8664.y << 8u)) | (_8664.z << 16u)) | (_8664.w << 24u)));
            int _8360 = _1129 + 3;
            int2 _8706 = int2(_73.get_width(), _73.get_height());
            int _8707 = _8706.x;
            uint4 _8721 = uint4((_73.read(uint2(int2(spvSMod(_8360, _8707), _8360 / _8707)), 0) * 255.0) + float4(0.5));
            float _8680 = as_type<float>(((_8721.x | (_8721.y << 8u)) | (_8721.z << 16u)) | (_8721.w << 24u));
            int _8672 = _1129 + 4;
            int2 _8753 = int2(_73.get_width(), _73.get_height());
            int _8754 = _8753.x;
            uint4 _8768 = uint4((_73.read(uint2(int2(spvSMod(_8672, _8754), _8672 / _8754)), 0) * 255.0) + float4(0.5));
            float _10646;
            if (_8346 == 1)
            {
                _10646 = dot(_8358, float2(_8680, as_type<float>(((_8768.x | (_8768.y << 8u)) | (_8768.z << 16u)) | (_8768.w << 24u))));
            }
            else
            {
                float _10647;
                if (_8346 == 2)
                {
                    _10647 = length(_8358) * _8680;
                }
                else
                {
                    _10647 = fract(((precise::atan2(_8358.y, _8358.x) * 0.15915493667125701904296875) + 0.5) - _8680);
                }
                _10646 = _10647;
            }
            int _8392 = _1129 + 5;
            int2 _8794 = int2(_73.get_width(), _73.get_height());
            int _8795 = _8794.x;
            uint4 _8809 = uint4((_73.read(uint2(int2(spvSMod(_8392, _8795), _8392 / _8795)), 0) * 255.0) + float4(0.5));
            int _8394 = int(((_8809.x | (_8809.y << 8u)) | (_8809.z << 16u)) | (_8809.w << 24u));
            float _10648;
            if (_8394 == 1)
            {
                _10648 = fract(_10646);
            }
            else
            {
                _10648 = _10646;
            }
            float _10649;
            if (_8394 == 2)
            {
                _10649 = 1.0 - abs(mod(_10648, 2.0) - 1.0);
            }
            else
            {
                _10649 = _10648;
            }
            int _8411 = _1129 + 6;
            int2 _8835 = int2(_73.get_width(), _73.get_height());
            int _8836 = _8835.x;
            uint4 _8850 = uint4((_73.read(uint2(int2(spvSMod(_8411, _8836), _8411 / _8836)), 0) * 255.0) + float4(0.5));
            int _8413 = int(((_8850.x | (_8850.y << 8u)) | (_8850.z << 16u)) | (_8850.w << 24u));
            int _8415 = _1129 + 7;
            if (_8413 == 0)
            {
                _10657 = float4(0.0);
                break;
            }
            if ((_8413 == 1) || (_10649 <= 0.0))
            {
                int _8427 = _1129 + 8;
                int2 _8864 = int2(_73.get_width(), _73.get_height());
                int _8865 = _8864.x;
                _10657 = float4(uint4((_73.read(uint2(int2(spvSMod(_8427, _8865), _8427 / _8865)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            if (_10649 >= 1.0)
            {
                int _8437 = (_8415 + (2 * _8413)) - 1;
                int2 _8893 = int2(_73.get_width(), _73.get_height());
                int _8894 = _8893.x;
                _10657 = float4(uint4((_73.read(uint2(int2(spvSMod(_8437, _8894), _8437 / _8894)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            int _10652;
            _10652 = _8415;
            int _10650 = 1;
            for (;;)
            {
                bool _8445 = _10650 < (_8413 - 1);
                bool _8453;
                if (_8445)
                {
                    int _8449 = _10652 + 2;
                    int2 _8940 = int2(_73.get_width(), _73.get_height());
                    int _8941 = _8940.x;
                    uint4 _8955 = uint4((_73.read(uint2(int2(spvSMod(_8449, _8941), _8449 / _8941)), 0) * 255.0) + float4(0.5));
                    _8453 = _10649 > as_type<float>(((_8955.x | (_8955.y << 8u)) | (_8955.z << 16u)) | (_8955.w << 24u));
                }
                else
                {
                    _8453 = _8445;
                }
                if (_8453)
                {
                    _10652 += 2;
                    _10650++;
                    continue;
                }
                else
                {
                    break;
                }
            }
            int2 _8987 = int2(_73.get_width(), _73.get_height());
            int _8988 = _8987.x;
            uint4 _9002 = uint4((_73.read(uint2(int2(spvSMod(_10652, _8988), _10652 / _8988)), 0) * 255.0) + float4(0.5));
            float _8961 = as_type<float>(((_9002.x | (_9002.y << 8u)) | (_9002.z << 16u)) | (_9002.w << 24u));
            int _8464 = _10652 + 2;
            int2 _9034 = int2(_73.get_width(), _73.get_height());
            int _9035 = _9034.x;
            uint4 _9049 = uint4((_73.read(uint2(int2(spvSMod(_8464, _9035), _8464 / _9035)), 0) * 255.0) + float4(0.5));
            float _9008 = as_type<float>(((_9049.x | (_9049.y << 8u)) | (_9049.z << 16u)) | (_9049.w << 24u));
            int _8467 = _10652 + 1;
            int2 _9063 = int2(_73.get_width(), _73.get_height());
            int _9064 = _9063.x;
            int _8470 = _10652 + 3;
            int2 _9092 = int2(_73.get_width(), _73.get_height());
            int _9093 = _9092.x;
            float _10655;
            if (_9008 > _8961)
            {
                _10655 = fast::clamp((_10649 - _8961) / (_9008 - _8961), 0.0, 1.0);
            }
            else
            {
                _10655 = 0.0;
            }
            _10657 = mix(float4(uint4((_73.read(uint2(int2(spvSMod(_8467, _9064), _8467 / _9064)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_73.read(uint2(int2(spvSMod(_8470, _9093), _8470 / _9093)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_10655));
            break;
        } while(false);
        bool _1133 = _877 == 4;
        bool _1135 = _877 == 5;
        float4 _10666;
        if ((_1133 || _1135) || (_877 == 6))
        {
            int2 _9163 = int2(_73.get_width(), _73.get_height());
            int _9164 = _9163.x;
            uint4 _9178 = uint4((_73.read(uint2(int2(spvSMod(_972, _9164), _972 / _9164)), 0) * 255.0) + float4(0.5));
            int _9129 = in.m_463 + 11;
            int2 _9210 = int2(_73.get_width(), _73.get_height());
            int _9211 = _9210.x;
            uint4 _9225 = uint4((_73.read(uint2(int2(spvSMod(_9129, _9211), _9129 / _9211)), 0) * 255.0) + float4(0.5));
            int _9115 = in.m_463 + 12;
            int2 _9267 = int2(_73.get_width(), _73.get_height());
            int _9268 = _9267.x;
            uint4 _9282 = uint4((_73.read(uint2(int2(spvSMod(_9115, _9268), _9115 / _9268)), 0) * 255.0) + float4(0.5));
            int _9233 = in.m_463 + 13;
            int2 _9314 = int2(_73.get_width(), _73.get_height());
            int _9315 = _9314.x;
            uint4 _9329 = uint4((_73.read(uint2(int2(spvSMod(_9233, _9315), _9233 / _9315)), 0) * 255.0) + float4(0.5));
            float4 _9121 = float4(as_type<float>(((_9178.x | (_9178.y << 8u)) | (_9178.z << 16u)) | (_9178.w << 24u)), as_type<float>(((_9225.x | (_9225.y << 8u)) | (_9225.z << 16u)) | (_9225.w << 24u)), as_type<float>(((_9282.x | (_9282.y << 8u)) | (_9282.z << 16u)) | (_9282.w << 24u)), as_type<float>(((_9329.x | (_9329.y << 8u)) | (_9329.z << 16u)) | (_9329.w << 24u)));
            int _1148 = in.m_463 + 14;
            int2 _9385 = int2(_73.get_width(), _73.get_height());
            int _9386 = _9385.x;
            uint4 _9400 = uint4((_73.read(uint2(int2(spvSMod(_1148, _9386), _1148 / _9386)), 0) * 255.0) + float4(0.5));
            int _9351 = in.m_463 + 15;
            int2 _9432 = int2(_73.get_width(), _73.get_height());
            int _9433 = _9432.x;
            uint4 _9447 = uint4((_73.read(uint2(int2(spvSMod(_9351, _9433), _9351 / _9433)), 0) * 255.0) + float4(0.5));
            int _9337 = in.m_463 + 16;
            int2 _9489 = int2(_73.get_width(), _73.get_height());
            int _9490 = _9489.x;
            uint4 _9504 = uint4((_73.read(uint2(int2(spvSMod(_9337, _9490), _9337 / _9490)), 0) * 255.0) + float4(0.5));
            int _9455 = in.m_463 + 17;
            int2 _9536 = int2(_73.get_width(), _73.get_height());
            int _9537 = _9536.x;
            uint4 _9551 = uint4((_73.read(uint2(int2(spvSMod(_9455, _9537), _9455 / _9537)), 0) * 255.0) + float4(0.5));
            float4 _9343 = float4(as_type<float>(((_9400.x | (_9400.y << 8u)) | (_9400.z << 16u)) | (_9400.w << 24u)), as_type<float>(((_9447.x | (_9447.y << 8u)) | (_9447.z << 16u)) | (_9447.w << 24u)), as_type<float>(((_9504.x | (_9504.y << 8u)) | (_9504.z << 16u)) | (_9504.w << 24u)), as_type<float>(((_9551.x | (_9551.y << 8u)) | (_9551.z << 16u)) | (_9551.w << 24u)));
            int _1153 = in.m_463 + 4;
            int2 _9614 = int2(_73.get_width(), _73.get_height());
            int _9615 = _9614.x;
            uint4 _9629 = uint4((_73.read(uint2(int2(spvSMod(_1153, _9615), _1153 / _9615)), 0) * 255.0) + float4(0.5));
            int _9580 = in.m_463 + 5;
            int2 _9661 = int2(_73.get_width(), _73.get_height());
            int _9662 = _9661.x;
            uint4 _9676 = uint4((_73.read(uint2(int2(spvSMod(_9580, _9662), _9580 / _9662)), 0) * 255.0) + float4(0.5));
            int _9563 = in.m_463 + 6;
            int2 _9718 = int2(_73.get_width(), _73.get_height());
            int _9719 = _9718.x;
            uint4 _9733 = uint4((_73.read(uint2(int2(spvSMod(_9563, _9719), _9563 / _9719)), 0) * 255.0) + float4(0.5));
            int _9684 = in.m_463 + 7;
            int2 _9765 = int2(_73.get_width(), _73.get_height());
            int _9766 = _9765.x;
            uint4 _9780 = uint4((_73.read(uint2(int2(spvSMod(_9684, _9766), _9684 / _9766)), 0) * 255.0) + float4(0.5));
            int _9570 = in.m_463 + 8;
            int2 _9822 = int2(_73.get_width(), _73.get_height());
            int _9823 = _9822.x;
            uint4 _9837 = uint4((_73.read(uint2(int2(spvSMod(_9570, _9823), _9570 / _9823)), 0) * 255.0) + float4(0.5));
            int _9788 = in.m_463 + 9;
            int2 _9869 = int2(_73.get_width(), _73.get_height());
            int _9870 = _9869.x;
            uint4 _9884 = uint4((_73.read(uint2(int2(spvSMod(_9788, _9870), _9788 / _9870)), 0) * 255.0) + float4(0.5));
            float2 _1160 = (((float2(as_type<float>(((_9629.x | (_9629.y << 8u)) | (_9629.z << 16u)) | (_9629.w << 24u)), as_type<float>(((_9676.x | (_9676.y << 8u)) | (_9676.z << 16u)) | (_9676.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_9733.x | (_9733.y << 8u)) | (_9733.z << 16u)) | (_9733.w << 24u)), as_type<float>(((_9780.x | (_9780.y << 8u)) | (_9780.z << 16u)) | (_9780.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_9837.x | (_9837.y << 8u)) | (_9837.z << 16u)) | (_9837.w << 24u)), as_type<float>(((_9884.x | (_9884.y << 8u)) | (_9884.z << 16u)) | (_9884.w << 24u)))) - _9121.xy;
            float4 _1176 = _1168.sample(_1168Smplr, mix(_9343.xy, _9343.zw, _1160 / (_9121.zw - _9121.xy)));
            float4 _10667;
            if (_1133)
            {
                _10667 = _10657 * _1176;
            }
            else
            {
                if (!_1135)
                {
                    int _1198 = in.m_463 + 3;
                    int2 _9916 = int2(_73.get_width(), _73.get_height());
                    int _9917 = _9916.x;
                    uint4 _9931 = uint4((_73.read(uint2(int2(spvSMod(_1198, _9917), _1198 / _9917)), 0) * 255.0) + float4(0.5));
                    float _1202 = as_type<float>(((_9931.x | (_9931.y << 8u)) | (_9931.z << 16u)) | (_9931.w << 24u)) * _10645;
                    out.m_966 = float4((_10657.xyz * _1176.xyz) * _1202, (_10657.w * _1176.w) * _1202);
                    break;
                }
                float4 _10632 = _10657;
                _10632.w = _10657.w * _1176.w;
                _10667 = _10632;
            }
            _10666 = _10667;
        }
        else
        {
            _10666 = _10657;
        }
        int _1227 = in.m_463 + 3;
        int2 _9963 = int2(_73.get_width(), _73.get_height());
        int _9964 = _9963.x;
        uint4 _9978 = uint4((_73.read(uint2(int2(spvSMod(_1227, _9964), _1227 / _9964)), 0) * 255.0) + float4(0.5));
        out.m_966 = float4(_10666.xyz, (_10666.w * as_type<float>(((_9978.x | (_9978.y << 8u)) | (_9978.z << 16u)) | (_9978.w << 24u))) * _10645);
        break;
    } while(false);
    return out;
}

