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

constant bool _18101 = {};

struct main0_out
{
    float4 m_1014 [[color(0)]];
};

struct main0_in
{
    float2 m_296 [[user(locn0)]];
    int m_467 [[user(locn1)]];
};

fragment main0_out main0(main0_in in [[stage_in]], texture2d<float> _77 [[texture(0)]], texture2d<float> _1339 [[texture(1)]], sampler _77Smplr [[sampler(0)]], sampler _1339Smplr [[sampler(1)]])
{
    main0_out out = {};
    do
    {
        int2 _1616 = int2(_77.get_width(), _77.get_height());
        int _1617 = _1616.x;
        uint4 _1631 = uint4((_77.read(uint2(int2(spvSMod(in.m_467, _1617), in.m_467 / _1617)), 0) * 255.0) + float4(0.5));
        int _925 = int(((_1631.x | (_1631.y << 8u)) | (_1631.z << 16u)) | (_1631.w << 24u));
        bool _927 = _925 == 0;
        bool _936;
        if (_927)
        {
            int _931 = in.m_467 + 1;
            int2 _1657 = int2(_77.get_width(), _77.get_height());
            int _1658 = _1657.x;
            uint4 _1672 = uint4((_77.read(uint2(int2(spvSMod(_931, _1658), _931 / _1658)), 0) * 255.0) + float4(0.5));
            _936 = int(((_1672.x | (_1672.y << 8u)) | (_1672.z << 16u)) | (_1672.w << 24u)) == 0;
        }
        else
        {
            _936 = _927;
        }
        if (_936)
        {
            int _941 = in.m_467 + 2;
            int2 _1698 = int2(_77.get_width(), _77.get_height());
            int _1699 = _1698.x;
            uint4 _1713 = uint4((_77.read(uint2(int2(spvSMod(_941, _1699), _941 / _1699)), 0) * 255.0) + float4(0.5));
            int _944 = int(((_1713.x | (_1713.y << 8u)) | (_1713.z << 16u)) | (_1713.w << 24u));
            int2 _1739 = int2(_77.get_width(), _77.get_height());
            int _1740 = _1739.x;
            uint4 _1754 = uint4((_77.read(uint2(int2(spvSMod(_944, _1740), _944 / _1740)), 0) * 255.0) + float4(0.5));
            if (int(((_1754.x | (_1754.y << 8u)) | (_1754.z << 16u)) | (_1754.w << 24u)) == 0)
            {
                int _954 = in.m_467 + 10;
                int2 _1810 = int2(_77.get_width(), _77.get_height());
                int _1811 = _1810.x;
                uint4 _1825 = uint4((_77.read(uint2(int2(spvSMod(_954, _1811), _954 / _1811)), 0) * 255.0) + float4(0.5));
                int _1776 = in.m_467 + 11;
                int2 _1857 = int2(_77.get_width(), _77.get_height());
                int _1858 = _1857.x;
                uint4 _1872 = uint4((_77.read(uint2(int2(spvSMod(_1776, _1858), _1776 / _1858)), 0) * 255.0) + float4(0.5));
                int _1762 = in.m_467 + 12;
                int2 _1914 = int2(_77.get_width(), _77.get_height());
                int _1915 = _1914.x;
                uint4 _1929 = uint4((_77.read(uint2(int2(spvSMod(_1762, _1915), _1762 / _1915)), 0) * 255.0) + float4(0.5));
                int _1880 = in.m_467 + 13;
                int2 _1961 = int2(_77.get_width(), _77.get_height());
                int _1962 = _1961.x;
                uint4 _1976 = uint4((_77.read(uint2(int2(spvSMod(_1880, _1962), _1880 / _1962)), 0) * 255.0) + float4(0.5));
                float4 _1768 = float4(as_type<float>(((_1825.x | (_1825.y << 8u)) | (_1825.z << 16u)) | (_1825.w << 24u)), as_type<float>(((_1872.x | (_1872.y << 8u)) | (_1872.z << 16u)) | (_1872.w << 24u)), as_type<float>(((_1929.x | (_1929.y << 8u)) | (_1929.z << 16u)) | (_1929.w << 24u)), as_type<float>(((_1976.x | (_1976.y << 8u)) | (_1976.z << 16u)) | (_1976.w << 24u)));
                int _959 = in.m_467 + 4;
                int2 _2039 = int2(_77.get_width(), _77.get_height());
                int _2040 = _2039.x;
                uint4 _2054 = uint4((_77.read(uint2(int2(spvSMod(_959, _2040), _959 / _2040)), 0) * 255.0) + float4(0.5));
                int _2005 = in.m_467 + 5;
                int2 _2086 = int2(_77.get_width(), _77.get_height());
                int _2087 = _2086.x;
                uint4 _2101 = uint4((_77.read(uint2(int2(spvSMod(_2005, _2087), _2005 / _2087)), 0) * 255.0) + float4(0.5));
                int _1988 = in.m_467 + 6;
                int2 _2143 = int2(_77.get_width(), _77.get_height());
                int _2144 = _2143.x;
                uint4 _2158 = uint4((_77.read(uint2(int2(spvSMod(_1988, _2144), _1988 / _2144)), 0) * 255.0) + float4(0.5));
                int _2109 = in.m_467 + 7;
                int2 _2190 = int2(_77.get_width(), _77.get_height());
                int _2191 = _2190.x;
                uint4 _2205 = uint4((_77.read(uint2(int2(spvSMod(_2109, _2191), _2109 / _2191)), 0) * 255.0) + float4(0.5));
                int _1995 = in.m_467 + 8;
                int2 _2247 = int2(_77.get_width(), _77.get_height());
                int _2248 = _2247.x;
                uint4 _2262 = uint4((_77.read(uint2(int2(spvSMod(_1995, _2248), _1995 / _2248)), 0) * 255.0) + float4(0.5));
                int _2213 = in.m_467 + 9;
                int2 _2294 = int2(_77.get_width(), _77.get_height());
                int _2295 = _2294.x;
                uint4 _2309 = uint4((_77.read(uint2(int2(spvSMod(_2213, _2295), _2213 / _2295)), 0) * 255.0) + float4(0.5));
                float2 _1997 = ((float2(as_type<float>(((_2054.x | (_2054.y << 8u)) | (_2054.z << 16u)) | (_2054.w << 24u)), as_type<float>(((_2101.x | (_2101.y << 8u)) | (_2101.z << 16u)) | (_2101.w << 24u))) * in.m_296.x) + (float2(as_type<float>(((_2158.x | (_2158.y << 8u)) | (_2158.z << 16u)) | (_2158.w << 24u)), as_type<float>(((_2205.x | (_2205.y << 8u)) | (_2205.z << 16u)) | (_2205.w << 24u))) * in.m_296.y)) + float2(as_type<float>(((_2262.x | (_2262.y << 8u)) | (_2262.z << 16u)) | (_2262.w << 24u)), as_type<float>(((_2309.x | (_2309.y << 8u)) | (_2309.z << 16u)) | (_2309.w << 24u)));
                bool _968 = all(_1997 >= _1768.xy);
                bool _976;
                if (_968)
                {
                    _976 = all(_1997 < _1768.zw);
                }
                else
                {
                    _976 = _968;
                }
                if (_976)
                {
                    int _981 = _944 + 1;
                    int2 _2323 = int2(_77.get_width(), _77.get_height());
                    int _2324 = _2323.x;
                    float4 _2317 = float4(uint4((_77.read(uint2(int2(spvSMod(_981, _2324), _981 / _2324)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    float2 _998 = fast::clamp(fast::min(_1997 - _1768.xy, _1768.zw - _1997) + float2(0.5), float2(0.0), float2(1.0));
                    int _1000 = in.m_467 + 3;
                    int2 _2370 = int2(_77.get_width(), _77.get_height());
                    int _2371 = _2370.x;
                    uint4 _2385 = uint4((_77.read(uint2(int2(spvSMod(_1000, _2371), _1000 / _2371)), 0) * 255.0) + float4(0.5));
                    _2317.w = _2317.w * ((as_type<float>(((_2385.x | (_2385.y << 8u)) | (_2385.z << 16u)) | (_2385.w << 24u)) * _998.x) * _998.y);
                    out.m_1014 = _2317;
                    break;
                }
                discard_fragment();
            }
        }
        int _1020 = in.m_467 + 10;
        if (_925 == 2)
        {
            int _1027 = in.m_467 + 4;
            int2 _2448 = int2(_77.get_width(), _77.get_height());
            int _2449 = _2448.x;
            uint4 _2463 = uint4((_77.read(uint2(int2(spvSMod(_1027, _2449), _1027 / _2449)), 0) * 255.0) + float4(0.5));
            int _2414 = in.m_467 + 5;
            int2 _2495 = int2(_77.get_width(), _77.get_height());
            int _2496 = _2495.x;
            uint4 _2510 = uint4((_77.read(uint2(int2(spvSMod(_2414, _2496), _2414 / _2496)), 0) * 255.0) + float4(0.5));
            int _2397 = in.m_467 + 6;
            int2 _2552 = int2(_77.get_width(), _77.get_height());
            int _2553 = _2552.x;
            uint4 _2567 = uint4((_77.read(uint2(int2(spvSMod(_2397, _2553), _2397 / _2553)), 0) * 255.0) + float4(0.5));
            int _2518 = in.m_467 + 7;
            int2 _2599 = int2(_77.get_width(), _77.get_height());
            int _2600 = _2599.x;
            uint4 _2614 = uint4((_77.read(uint2(int2(spvSMod(_2518, _2600), _2518 / _2600)), 0) * 255.0) + float4(0.5));
            int _2404 = in.m_467 + 8;
            int2 _2656 = int2(_77.get_width(), _77.get_height());
            int _2657 = _2656.x;
            uint4 _2671 = uint4((_77.read(uint2(int2(spvSMod(_2404, _2657), _2404 / _2657)), 0) * 255.0) + float4(0.5));
            int _2622 = in.m_467 + 9;
            int2 _2703 = int2(_77.get_width(), _77.get_height());
            int _2704 = _2703.x;
            uint4 _2718 = uint4((_77.read(uint2(int2(spvSMod(_2622, _2704), _2622 / _2704)), 0) * 255.0) + float4(0.5));
            float2 _2406 = ((float2(as_type<float>(((_2463.x | (_2463.y << 8u)) | (_2463.z << 16u)) | (_2463.w << 24u)), as_type<float>(((_2510.x | (_2510.y << 8u)) | (_2510.z << 16u)) | (_2510.w << 24u))) * in.m_296.x) + (float2(as_type<float>(((_2567.x | (_2567.y << 8u)) | (_2567.z << 16u)) | (_2567.w << 24u)), as_type<float>(((_2614.x | (_2614.y << 8u)) | (_2614.z << 16u)) | (_2614.w << 24u))) * in.m_296.y)) + float2(as_type<float>(((_2671.x | (_2671.y << 8u)) | (_2671.z << 16u)) | (_2671.w << 24u)), as_type<float>(((_2718.x | (_2718.y << 8u)) | (_2718.z << 16u)) | (_2718.w << 24u)));
            int2 _2774 = int2(_77.get_width(), _77.get_height());
            int _2775 = _2774.x;
            uint4 _2789 = uint4((_77.read(uint2(int2(spvSMod(_1020, _2775), _1020 / _2775)), 0) * 255.0) + float4(0.5));
            int _2740 = in.m_467 + 11;
            int2 _2821 = int2(_77.get_width(), _77.get_height());
            int _2822 = _2821.x;
            uint4 _2836 = uint4((_77.read(uint2(int2(spvSMod(_2740, _2822), _2740 / _2822)), 0) * 255.0) + float4(0.5));
            int _2726 = in.m_467 + 12;
            int2 _2878 = int2(_77.get_width(), _77.get_height());
            int _2879 = _2878.x;
            uint4 _2893 = uint4((_77.read(uint2(int2(spvSMod(_2726, _2879), _2726 / _2879)), 0) * 255.0) + float4(0.5));
            int _2844 = in.m_467 + 13;
            int2 _2925 = int2(_77.get_width(), _77.get_height());
            int _2926 = _2925.x;
            uint4 _2940 = uint4((_77.read(uint2(int2(spvSMod(_2844, _2926), _2844 / _2926)), 0) * 255.0) + float4(0.5));
            float4 _2732 = float4(as_type<float>(((_2789.x | (_2789.y << 8u)) | (_2789.z << 16u)) | (_2789.w << 24u)), as_type<float>(((_2836.x | (_2836.y << 8u)) | (_2836.z << 16u)) | (_2836.w << 24u)), as_type<float>(((_2893.x | (_2893.y << 8u)) | (_2893.z << 16u)) | (_2893.w << 24u)), as_type<float>(((_2940.x | (_2940.y << 8u)) | (_2940.z << 16u)) | (_2940.w << 24u)));
            int _1038 = in.m_467 + 14;
            int2 _2996 = int2(_77.get_width(), _77.get_height());
            int _2997 = _2996.x;
            uint4 _3011 = uint4((_77.read(uint2(int2(spvSMod(_1038, _2997), _1038 / _2997)), 0) * 255.0) + float4(0.5));
            float _2970 = as_type<float>(((_3011.x | (_3011.y << 8u)) | (_3011.z << 16u)) | (_3011.w << 24u));
            int _2962 = in.m_467 + 15;
            int2 _3043 = int2(_77.get_width(), _77.get_height());
            int _3044 = _3043.x;
            uint4 _3058 = uint4((_77.read(uint2(int2(spvSMod(_2962, _3044), _2962 / _3044)), 0) * 255.0) + float4(0.5));
            float _3017 = as_type<float>(((_3058.x | (_3058.y << 8u)) | (_3058.z << 16u)) | (_3058.w << 24u));
            int _2948 = in.m_467 + 16;
            int2 _3100 = int2(_77.get_width(), _77.get_height());
            int _3101 = _3100.x;
            uint4 _3115 = uint4((_77.read(uint2(int2(spvSMod(_2948, _3101), _2948 / _3101)), 0) * 255.0) + float4(0.5));
            float _3074 = as_type<float>(((_3115.x | (_3115.y << 8u)) | (_3115.z << 16u)) | (_3115.w << 24u));
            int _3066 = in.m_467 + 17;
            int2 _3147 = int2(_77.get_width(), _77.get_height());
            int _3148 = _3147.x;
            uint4 _3162 = uint4((_77.read(uint2(int2(spvSMod(_3066, _3148), _3066 / _3148)), 0) * 255.0) + float4(0.5));
            float _3121 = as_type<float>(((_3162.x | (_3162.y << 8u)) | (_3162.z << 16u)) | (_3162.w << 24u));
            int _1043 = in.m_467 + 18;
            int2 _3194 = int2(_77.get_width(), _77.get_height());
            int _3195 = _3194.x;
            uint4 _3209 = uint4((_77.read(uint2(int2(spvSMod(_1043, _3195), _1043 / _3195)), 0) * 255.0) + float4(0.5));
            float _1046 = fast::max(as_type<float>(((_3209.x | (_3209.y << 8u)) | (_3209.z << 16u)) | (_3209.w << 24u)), 0.0);
            float2 _3224 = (_2732.zw - _2732.xy) * 0.5;
            float2 _3230 = _2406 - (_2732.xy + _3224);
            float _18373;
            if (_3230.y < 0.0)
            {
                _18373 = (_3230.x < 0.0) ? _2970 : _3017;
            }
            else
            {
                _18373 = (_3230.x < 0.0) ? _3121 : _3074;
            }
            float2 _3266 = (abs(_3230) - _3224) + float2(_18373);
            float _3279 = (length(fast::max(_3266, float2(0.0))) + fast::min(fast::max(_3266.x, _3266.y), 0.0)) - _18373;
            float _1059 = -_1046;
            float4 _1063 = _2732 + float4(_1046, _1046, _1059, _1059);
            float4 _1069 = fast::max(float4(_2970, _3017, _3074, _3121) - float4(_1046), float4(0.0));
            float2 _3292 = _1063.xy;
            float2 _3294 = (_1063.zw - _3292) * 0.5;
            float2 _3300 = _2406 - (_3292 + _3294);
            float _18376;
            if (_3300.y < 0.0)
            {
                float _18375;
                if (_3300.x < 0.0)
                {
                    _18375 = _1069.x;
                }
                else
                {
                    _18375 = _1069.y;
                }
                _18376 = _18375;
            }
            else
            {
                float _18374;
                if (_3300.x < 0.0)
                {
                    _18374 = _1069.w;
                }
                else
                {
                    _18374 = _1069.z;
                }
                _18376 = _18374;
            }
            float2 _3336 = (abs(_3300) - _3294) + float2(_18376);
            float _1077 = fwidth(_3279);
            float _1079 = fast::max(_1077, 9.9999997473787516355514526367188e-05);
            float _18563 = (_1046 <= 0.0) ? 0.0 : (fast::clamp(0.5 - (_3279 / _1079), 0.0, 1.0) * (1.0 - fast::clamp(0.5 - (((length(fast::max(_3336, float2(0.0))) + fast::min(fast::max(_3336.x, _3336.y), 0.0)) - _18376) / _1079), 0.0, 1.0)));
            if (_18563 <= 0.0)
            {
                discard_fragment();
            }
            float _18453;
            do
            {
                int _3361 = in.m_467 + 1;
                int2 _3422 = int2(_77.get_width(), _77.get_height());
                int _3423 = _3422.x;
                uint4 _3437 = uint4((_77.read(uint2(int2(spvSMod(_3361, _3423), _3361 / _3423)), 0) * 255.0) + float4(0.5));
                if (int(((_3437.x | (_3437.y << 8u)) | (_3437.z << 16u)) | (_3437.w << 24u)) == 0)
                {
                    _18453 = 1.0;
                    break;
                }
                float _18379;
                _18379 = 0.0;
                bool _18406;
                float _18530;
                bool _18409;
                for (int _18378 = 0; _18378 < 4; _18409 = _18406, _18379 = _18530, _18378++)
                {
                    float2 _3384 = in.m_296 + ((float2(float(_18378 & 1), float(_18378 >> 1)) * 0.5) - float2(0.25));
                    do
                    {
                        int2 _3613 = int2(_77.get_width(), _77.get_height());
                        int _3614 = _3613.x;
                        uint4 _3628 = uint4((_77.read(uint2(int2(spvSMod(_3361, _3614), _3361 / _3614)), 0) * 255.0) + float4(0.5));
                        int _3466 = int(((_3628.x | (_3628.y << 8u)) | (_3628.z << 16u)) | (_3628.w << 24u));
                        bool _18396;
                        bool _18407;
                        int _18380 = _3466;
                        for (;;)
                        {
                            if (_18380 != 0)
                            {
                                int _3473 = _18380 + 2;
                                int2 _3691 = int2(_77.get_width(), _77.get_height());
                                int _3692 = _3691.x;
                                uint4 _3706 = uint4((_77.read(uint2(int2(spvSMod(_3473, _3692), _3473 / _3692)), 0) * 255.0) + float4(0.5));
                                int _3657 = _18380 + 3;
                                int2 _3738 = int2(_77.get_width(), _77.get_height());
                                int _3739 = _3738.x;
                                uint4 _3753 = uint4((_77.read(uint2(int2(spvSMod(_3657, _3739), _3657 / _3739)), 0) * 255.0) + float4(0.5));
                                int _3640 = _18380 + 4;
                                int2 _3795 = int2(_77.get_width(), _77.get_height());
                                int _3796 = _3795.x;
                                uint4 _3810 = uint4((_77.read(uint2(int2(spvSMod(_3640, _3796), _3640 / _3796)), 0) * 255.0) + float4(0.5));
                                int _3761 = _18380 + 5;
                                int2 _3842 = int2(_77.get_width(), _77.get_height());
                                int _3843 = _3842.x;
                                uint4 _3857 = uint4((_77.read(uint2(int2(spvSMod(_3761, _3843), _3761 / _3843)), 0) * 255.0) + float4(0.5));
                                int _3647 = _18380 + 6;
                                int2 _3899 = int2(_77.get_width(), _77.get_height());
                                int _3900 = _3899.x;
                                uint4 _3914 = uint4((_77.read(uint2(int2(spvSMod(_3647, _3900), _3647 / _3900)), 0) * 255.0) + float4(0.5));
                                int _3865 = _18380 + 7;
                                int2 _3946 = int2(_77.get_width(), _77.get_height());
                                int _3947 = _3946.x;
                                uint4 _3961 = uint4((_77.read(uint2(int2(spvSMod(_3865, _3947), _3865 / _3947)), 0) * 255.0) + float4(0.5));
                                float2 _3649 = ((float2(as_type<float>(((_3706.x | (_3706.y << 8u)) | (_3706.z << 16u)) | (_3706.w << 24u)), as_type<float>(((_3753.x | (_3753.y << 8u)) | (_3753.z << 16u)) | (_3753.w << 24u))) * _3384.x) + (float2(as_type<float>(((_3810.x | (_3810.y << 8u)) | (_3810.z << 16u)) | (_3810.w << 24u)), as_type<float>(((_3857.x | (_3857.y << 8u)) | (_3857.z << 16u)) | (_3857.w << 24u))) * _3384.y)) + float2(as_type<float>(((_3914.x | (_3914.y << 8u)) | (_3914.z << 16u)) | (_3914.w << 24u)), as_type<float>(((_3961.x | (_3961.y << 8u)) | (_3961.z << 16u)) | (_3961.w << 24u)));
                                int _3477 = _18380 + 1;
                                int2 _3987 = int2(_77.get_width(), _77.get_height());
                                int _3988 = _3987.x;
                                uint4 _4002 = uint4((_77.read(uint2(int2(spvSMod(_3477, _3988), _3477 / _3988)), 0) * 255.0) + float4(0.5));
                                if (int(((_4002.x | (_4002.y << 8u)) | (_4002.z << 16u)) | (_4002.w << 24u)) == 1)
                                {
                                    int _3483 = _18380 + 9;
                                    int2 _4028 = int2(_77.get_width(), _77.get_height());
                                    int _4029 = _4028.x;
                                    uint4 _4043 = uint4((_77.read(uint2(int2(spvSMod(_3483, _4029), _3483 / _4029)), 0) * 255.0) + float4(0.5));
                                    int _3485 = int(((_4043.x | (_4043.y << 8u)) | (_4043.z << 16u)) | (_4043.w << 24u));
                                    int _3487 = _18380 + 10;
                                    int _18387;
                                    _18387 = 0;
                                    int _18533;
                                    for (int _18385 = _3487; _18385 < (_3487 + (_3485 * 4)); _18387 = _18533, _18385 += 4)
                                    {
                                        int2 _4099 = int2(_77.get_width(), _77.get_height());
                                        int _4100 = _4099.x;
                                        uint4 _4114 = uint4((_77.read(uint2(int2(spvSMod(_18385, _4100), _18385 / _4100)), 0) * 255.0) + float4(0.5));
                                        float _4073 = as_type<float>(((_4114.x | (_4114.y << 8u)) | (_4114.z << 16u)) | (_4114.w << 24u));
                                        int _4065 = _18385 + 1;
                                        int2 _4146 = int2(_77.get_width(), _77.get_height());
                                        int _4147 = _4146.x;
                                        uint4 _4161 = uint4((_77.read(uint2(int2(spvSMod(_4065, _4147), _4065 / _4147)), 0) * 255.0) + float4(0.5));
                                        float _4120 = as_type<float>(((_4161.x | (_4161.y << 8u)) | (_4161.z << 16u)) | (_4161.w << 24u));
                                        int _4051 = _18385 + 2;
                                        int2 _4203 = int2(_77.get_width(), _77.get_height());
                                        int _4204 = _4203.x;
                                        uint4 _4218 = uint4((_77.read(uint2(int2(spvSMod(_4051, _4204), _4051 / _4204)), 0) * 255.0) + float4(0.5));
                                        int _4169 = _18385 + 3;
                                        int2 _4250 = int2(_77.get_width(), _77.get_height());
                                        int _4251 = _4250.x;
                                        uint4 _4265 = uint4((_77.read(uint2(int2(spvSMod(_4169, _4251), _4169 / _4251)), 0) * 255.0) + float4(0.5));
                                        float _4224 = as_type<float>(((_4265.x | (_4265.y << 8u)) | (_4265.z << 16u)) | (_4265.w << 24u));
                                        bool _3510 = (_4120 <= _3649.y) != (_4224 <= _3649.y);
                                        bool _3536;
                                        if (_3510)
                                        {
                                            _3536 = (_4073 + (((_3649.y - _4120) * (as_type<float>(((_4218.x | (_4218.y << 8u)) | (_4218.z << 16u)) | (_4218.w << 24u)) - _4073)) / (_4224 - _4120))) > _3649.x;
                                        }
                                        else
                                        {
                                            _3536 = _3510;
                                        }
                                        if (_3536)
                                        {
                                            _18533 = _18387 + ((_4224 > _4120) ? 1 : (-1));
                                        }
                                        else
                                        {
                                            _18533 = _18387;
                                        }
                                    }
                                    int _3552 = _18380 + 8;
                                    int2 _4291 = int2(_77.get_width(), _77.get_height());
                                    int _4292 = _4291.x;
                                    uint4 _4306 = uint4((_77.read(uint2(int2(spvSMod(_3552, _4292), _3552 / _4292)), 0) * 255.0) + float4(0.5));
                                    bool _18388;
                                    if ((((_4306.x | (_4306.y << 8u)) | (_4306.z << 16u)) | (_4306.w << 24u)) == 0u)
                                    {
                                        _18388 = _18387 == 0;
                                    }
                                    else
                                    {
                                        _18388 = (_18387 & 1) == 0;
                                    }
                                    if (_18388)
                                    {
                                        _18407 = false;
                                        _18396 = true;
                                        break;
                                    }
                                }
                                else
                                {
                                    int _3568 = _18380 + 8;
                                    int2 _4362 = int2(_77.get_width(), _77.get_height());
                                    int _4363 = _4362.x;
                                    uint4 _4377 = uint4((_77.read(uint2(int2(spvSMod(_3568, _4363), _3568 / _4363)), 0) * 255.0) + float4(0.5));
                                    int _4328 = _18380 + 9;
                                    int2 _4409 = int2(_77.get_width(), _77.get_height());
                                    int _4410 = _4409.x;
                                    uint4 _4424 = uint4((_77.read(uint2(int2(spvSMod(_4328, _4410), _4328 / _4410)), 0) * 255.0) + float4(0.5));
                                    int _4314 = _18380 + 10;
                                    int2 _4466 = int2(_77.get_width(), _77.get_height());
                                    int _4467 = _4466.x;
                                    uint4 _4481 = uint4((_77.read(uint2(int2(spvSMod(_4314, _4467), _4314 / _4467)), 0) * 255.0) + float4(0.5));
                                    int _4432 = _18380 + 11;
                                    int2 _4513 = int2(_77.get_width(), _77.get_height());
                                    int _4514 = _4513.x;
                                    uint4 _4528 = uint4((_77.read(uint2(int2(spvSMod(_4432, _4514), _4432 / _4514)), 0) * 255.0) + float4(0.5));
                                    float4 _4320 = float4(as_type<float>(((_4377.x | (_4377.y << 8u)) | (_4377.z << 16u)) | (_4377.w << 24u)), as_type<float>(((_4424.x | (_4424.y << 8u)) | (_4424.z << 16u)) | (_4424.w << 24u)), as_type<float>(((_4481.x | (_4481.y << 8u)) | (_4481.z << 16u)) | (_4481.w << 24u)), as_type<float>(((_4528.x | (_4528.y << 8u)) | (_4528.z << 16u)) | (_4528.w << 24u)));
                                    int _3571 = _18380 + 12;
                                    int2 _4584 = int2(_77.get_width(), _77.get_height());
                                    int _4585 = _4584.x;
                                    uint4 _4599 = uint4((_77.read(uint2(int2(spvSMod(_3571, _4585), _3571 / _4585)), 0) * 255.0) + float4(0.5));
                                    int _4550 = _18380 + 13;
                                    int2 _4631 = int2(_77.get_width(), _77.get_height());
                                    int _4632 = _4631.x;
                                    uint4 _4646 = uint4((_77.read(uint2(int2(spvSMod(_4550, _4632), _4550 / _4632)), 0) * 255.0) + float4(0.5));
                                    int _4536 = _18380 + 14;
                                    int2 _4688 = int2(_77.get_width(), _77.get_height());
                                    int _4689 = _4688.x;
                                    uint4 _4703 = uint4((_77.read(uint2(int2(spvSMod(_4536, _4689), _4536 / _4689)), 0) * 255.0) + float4(0.5));
                                    int _4654 = _18380 + 15;
                                    int2 _4735 = int2(_77.get_width(), _77.get_height());
                                    int _4736 = _4735.x;
                                    uint4 _4750 = uint4((_77.read(uint2(int2(spvSMod(_4654, _4736), _4654 / _4736)), 0) * 255.0) + float4(0.5));
                                    bool _18384;
                                    do
                                    {
                                        bool _4767 = any(_3649 < _4320.xy);
                                        bool _4776;
                                        if (!_4767)
                                        {
                                            _4776 = any(_3649 >= _4320.zw);
                                        }
                                        else
                                        {
                                            _4776 = _4767;
                                        }
                                        if (_4776)
                                        {
                                            _18384 = false;
                                            break;
                                        }
                                        float2 _4784 = (_4320.zw - _4320.xy) * 0.5;
                                        float2 _4790 = _3649 - (_4320.xy + _4784);
                                        float _18383;
                                        if (_4790.y < 0.0)
                                        {
                                            _18383 = (_4790.x < 0.0) ? as_type<float>(((_4599.x | (_4599.y << 8u)) | (_4599.z << 16u)) | (_4599.w << 24u)) : as_type<float>(((_4646.x | (_4646.y << 8u)) | (_4646.z << 16u)) | (_4646.w << 24u));
                                        }
                                        else
                                        {
                                            _18383 = (_4790.x < 0.0) ? as_type<float>(((_4750.x | (_4750.y << 8u)) | (_4750.z << 16u)) | (_4750.w << 24u)) : as_type<float>(((_4703.x | (_4703.y << 8u)) | (_4703.z << 16u)) | (_4703.w << 24u));
                                        }
                                        float2 _4828 = fast::max((abs(_4790) - _4784) + float2(_18383), float2(0.0));
                                        _18384 = dot(_4828, _4828) <= (_18383 * _18383);
                                        break;
                                    } while(false);
                                    if (!_18384)
                                    {
                                        _18407 = false;
                                        _18396 = true;
                                        break;
                                    }
                                }
                                int2 _4863 = int2(_77.get_width(), _77.get_height());
                                int _4864 = _4863.x;
                                uint4 _4878 = uint4((_77.read(uint2(int2(spvSMod(_18380, _4864), _18380 / _4864)), 0) * 255.0) + float4(0.5));
                                _18380 = int(((_4878.x | (_4878.y << 8u)) | (_4878.z << 16u)) | (_4878.w << 24u));
                                continue;
                            }
                            else
                            {
                                _18407 = _18409;
                                _18396 = false;
                                break;
                            }
                        }
                        if (_18396)
                        {
                            _18406 = _18407;
                            break;
                        }
                        _18406 = true;
                        break;
                    } while(false);
                    if (_18406)
                    {
                        _18530 = _18379 + 0.25;
                    }
                    else
                    {
                        _18530 = _18379;
                    }
                }
                _18453 = _18379;
                break;
            } while(false);
            float _1106 = fast::min(_18563, _18453);
            if (_1106 <= 0.0)
            {
                discard_fragment();
            }
            int _1114 = in.m_467 + 2;
            int2 _4904 = int2(_77.get_width(), _77.get_height());
            int _4905 = _4904.x;
            uint4 _4919 = uint4((_77.read(uint2(int2(spvSMod(_1114, _4905), _1114 / _4905)), 0) * 255.0) + float4(0.5));
            int _1117 = int(((_4919.x | (_4919.y << 8u)) | (_4919.z << 16u)) | (_4919.w << 24u));
            float4 _18465;
            do
            {
                int2 _5121 = int2(_77.get_width(), _77.get_height());
                int _5122 = _5121.x;
                uint4 _5136 = uint4((_77.read(uint2(int2(spvSMod(_1117, _5122), _1117 / _5122)), 0) * 255.0) + float4(0.5));
                int _4951 = int(((_5136.x | (_5136.y << 8u)) | (_5136.z << 16u)) | (_5136.w << 24u));
                if (_4951 == 0)
                {
                    int _4956 = _1117 + 1;
                    int2 _5150 = int2(_77.get_width(), _77.get_height());
                    int _5151 = _5150.x;
                    _18465 = float4(uint4((_77.read(uint2(int2(spvSMod(_4956, _5151), _4956 / _5151)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _4961 = _1117 + 1;
                int2 _5207 = int2(_77.get_width(), _77.get_height());
                int _5208 = _5207.x;
                uint4 _5222 = uint4((_77.read(uint2(int2(spvSMod(_4961, _5208), _4961 / _5208)), 0) * 255.0) + float4(0.5));
                int _5173 = _1117 + 2;
                int2 _5254 = int2(_77.get_width(), _77.get_height());
                int _5255 = _5254.x;
                uint4 _5269 = uint4((_77.read(uint2(int2(spvSMod(_5173, _5255), _5173 / _5255)), 0) * 255.0) + float4(0.5));
                float2 _4963 = in.m_296 - float2(as_type<float>(((_5222.x | (_5222.y << 8u)) | (_5222.z << 16u)) | (_5222.w << 24u)), as_type<float>(((_5269.x | (_5269.y << 8u)) | (_5269.z << 16u)) | (_5269.w << 24u)));
                int _4965 = _1117 + 3;
                int2 _5311 = int2(_77.get_width(), _77.get_height());
                int _5312 = _5311.x;
                uint4 _5326 = uint4((_77.read(uint2(int2(spvSMod(_4965, _5312), _4965 / _5312)), 0) * 255.0) + float4(0.5));
                float _5285 = as_type<float>(((_5326.x | (_5326.y << 8u)) | (_5326.z << 16u)) | (_5326.w << 24u));
                int _5277 = _1117 + 4;
                int2 _5358 = int2(_77.get_width(), _77.get_height());
                int _5359 = _5358.x;
                uint4 _5373 = uint4((_77.read(uint2(int2(spvSMod(_5277, _5359), _5277 / _5359)), 0) * 255.0) + float4(0.5));
                float _18454;
                if (_4951 == 1)
                {
                    _18454 = dot(_4963, float2(_5285, as_type<float>(((_5373.x | (_5373.y << 8u)) | (_5373.z << 16u)) | (_5373.w << 24u))));
                }
                else
                {
                    float _18455;
                    if (_4951 == 2)
                    {
                        _18455 = length(_4963) * _5285;
                    }
                    else
                    {
                        _18455 = fract(((precise::atan2(_4963.y, _4963.x) * 0.15915493667125701904296875) + 0.5) - _5285);
                    }
                    _18454 = _18455;
                }
                int _4997 = _1117 + 5;
                int2 _5399 = int2(_77.get_width(), _77.get_height());
                int _5400 = _5399.x;
                uint4 _5414 = uint4((_77.read(uint2(int2(spvSMod(_4997, _5400), _4997 / _5400)), 0) * 255.0) + float4(0.5));
                int _4999 = int(((_5414.x | (_5414.y << 8u)) | (_5414.z << 16u)) | (_5414.w << 24u));
                float _18456;
                if (_4999 == 1)
                {
                    _18456 = fract(_18454);
                }
                else
                {
                    _18456 = _18454;
                }
                float _18457;
                if (_4999 == 2)
                {
                    _18457 = 1.0 - abs(mod(_18456, 2.0) - 1.0);
                }
                else
                {
                    _18457 = _18456;
                }
                int _5016 = _1117 + 6;
                int2 _5440 = int2(_77.get_width(), _77.get_height());
                int _5441 = _5440.x;
                uint4 _5455 = uint4((_77.read(uint2(int2(spvSMod(_5016, _5441), _5016 / _5441)), 0) * 255.0) + float4(0.5));
                int _5018 = int(((_5455.x | (_5455.y << 8u)) | (_5455.z << 16u)) | (_5455.w << 24u));
                int _5020 = _1117 + 7;
                if (_5018 == 0)
                {
                    _18465 = float4(0.0);
                    break;
                }
                if ((_5018 == 1) || (_18457 <= 0.0))
                {
                    int _5032 = _1117 + 8;
                    int2 _5469 = int2(_77.get_width(), _77.get_height());
                    int _5470 = _5469.x;
                    _18465 = float4(uint4((_77.read(uint2(int2(spvSMod(_5032, _5470), _5032 / _5470)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                if (_18457 >= 1.0)
                {
                    int _5042 = (_5020 + (2 * _5018)) - 1;
                    int2 _5498 = int2(_77.get_width(), _77.get_height());
                    int _5499 = _5498.x;
                    _18465 = float4(uint4((_77.read(uint2(int2(spvSMod(_5042, _5499), _5042 / _5499)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _18460;
                _18460 = _5020;
                int _18458 = 1;
                for (;;)
                {
                    bool _5050 = _18458 < (_5018 - 1);
                    bool _5058;
                    if (_5050)
                    {
                        int _5054 = _18460 + 2;
                        int2 _5545 = int2(_77.get_width(), _77.get_height());
                        int _5546 = _5545.x;
                        uint4 _5560 = uint4((_77.read(uint2(int2(spvSMod(_5054, _5546), _5054 / _5546)), 0) * 255.0) + float4(0.5));
                        _5058 = _18457 > as_type<float>(((_5560.x | (_5560.y << 8u)) | (_5560.z << 16u)) | (_5560.w << 24u));
                    }
                    else
                    {
                        _5058 = _5050;
                    }
                    if (_5058)
                    {
                        _18460 += 2;
                        _18458++;
                        continue;
                    }
                    else
                    {
                        break;
                    }
                }
                int2 _5592 = int2(_77.get_width(), _77.get_height());
                int _5593 = _5592.x;
                uint4 _5607 = uint4((_77.read(uint2(int2(spvSMod(_18460, _5593), _18460 / _5593)), 0) * 255.0) + float4(0.5));
                float _5566 = as_type<float>(((_5607.x | (_5607.y << 8u)) | (_5607.z << 16u)) | (_5607.w << 24u));
                int _5069 = _18460 + 2;
                int2 _5639 = int2(_77.get_width(), _77.get_height());
                int _5640 = _5639.x;
                uint4 _5654 = uint4((_77.read(uint2(int2(spvSMod(_5069, _5640), _5069 / _5640)), 0) * 255.0) + float4(0.5));
                float _5613 = as_type<float>(((_5654.x | (_5654.y << 8u)) | (_5654.z << 16u)) | (_5654.w << 24u));
                int _5072 = _18460 + 1;
                int2 _5668 = int2(_77.get_width(), _77.get_height());
                int _5669 = _5668.x;
                int _5075 = _18460 + 3;
                int2 _5697 = int2(_77.get_width(), _77.get_height());
                int _5698 = _5697.x;
                float _18463;
                if (_5613 > _5566)
                {
                    _18463 = fast::clamp((_18457 - _5566) / (_5613 - _5566), 0.0, 1.0);
                }
                else
                {
                    _18463 = 0.0;
                }
                _18465 = mix(float4(uint4((_77.read(uint2(int2(spvSMod(_5072, _5669), _5072 / _5669)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_77.read(uint2(int2(spvSMod(_5075, _5698), _5075 / _5698)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_18463));
                break;
            } while(false);
            int _1126 = in.m_467 + 3;
            int2 _5744 = int2(_77.get_width(), _77.get_height());
            int _5745 = _5744.x;
            uint4 _5759 = uint4((_77.read(uint2(int2(spvSMod(_1126, _5745), _1126 / _5745)), 0) * 255.0) + float4(0.5));
            out.m_1014 = float4(_18465.xyz, (_18465.w * as_type<float>(((_5759.x | (_5759.y << 8u)) | (_5759.z << 16u)) | (_5759.w << 24u))) * _1106);
            break;
        }
        if (_927 || (_925 == 1))
        {
            int _1146 = in.m_467 + 4;
            int2 _5822 = int2(_77.get_width(), _77.get_height());
            int _5823 = _5822.x;
            uint4 _5837 = uint4((_77.read(uint2(int2(spvSMod(_1146, _5823), _1146 / _5823)), 0) * 255.0) + float4(0.5));
            int _5788 = in.m_467 + 5;
            int2 _5869 = int2(_77.get_width(), _77.get_height());
            int _5870 = _5869.x;
            uint4 _5884 = uint4((_77.read(uint2(int2(spvSMod(_5788, _5870), _5788 / _5870)), 0) * 255.0) + float4(0.5));
            int _5771 = in.m_467 + 6;
            int2 _5926 = int2(_77.get_width(), _77.get_height());
            int _5927 = _5926.x;
            uint4 _5941 = uint4((_77.read(uint2(int2(spvSMod(_5771, _5927), _5771 / _5927)), 0) * 255.0) + float4(0.5));
            int _5892 = in.m_467 + 7;
            int2 _5973 = int2(_77.get_width(), _77.get_height());
            int _5974 = _5973.x;
            uint4 _5988 = uint4((_77.read(uint2(int2(spvSMod(_5892, _5974), _5892 / _5974)), 0) * 255.0) + float4(0.5));
            int _5778 = in.m_467 + 8;
            int2 _6030 = int2(_77.get_width(), _77.get_height());
            int _6031 = _6030.x;
            uint4 _6045 = uint4((_77.read(uint2(int2(spvSMod(_5778, _6031), _5778 / _6031)), 0) * 255.0) + float4(0.5));
            int _5996 = in.m_467 + 9;
            int2 _6077 = int2(_77.get_width(), _77.get_height());
            int _6078 = _6077.x;
            uint4 _6092 = uint4((_77.read(uint2(int2(spvSMod(_5996, _6078), _5996 / _6078)), 0) * 255.0) + float4(0.5));
            float2 _5780 = ((float2(as_type<float>(((_5837.x | (_5837.y << 8u)) | (_5837.z << 16u)) | (_5837.w << 24u)), as_type<float>(((_5884.x | (_5884.y << 8u)) | (_5884.z << 16u)) | (_5884.w << 24u))) * in.m_296.x) + (float2(as_type<float>(((_5941.x | (_5941.y << 8u)) | (_5941.z << 16u)) | (_5941.w << 24u)), as_type<float>(((_5988.x | (_5988.y << 8u)) | (_5988.z << 16u)) | (_5988.w << 24u))) * in.m_296.y)) + float2(as_type<float>(((_6045.x | (_6045.y << 8u)) | (_6045.z << 16u)) | (_6045.w << 24u)), as_type<float>(((_6092.x | (_6092.y << 8u)) | (_6092.z << 16u)) | (_6092.w << 24u)));
            int2 _6148 = int2(_77.get_width(), _77.get_height());
            int _6149 = _6148.x;
            uint4 _6163 = uint4((_77.read(uint2(int2(spvSMod(_1020, _6149), _1020 / _6149)), 0) * 255.0) + float4(0.5));
            int _6114 = in.m_467 + 11;
            int2 _6195 = int2(_77.get_width(), _77.get_height());
            int _6196 = _6195.x;
            uint4 _6210 = uint4((_77.read(uint2(int2(spvSMod(_6114, _6196), _6114 / _6196)), 0) * 255.0) + float4(0.5));
            int _6100 = in.m_467 + 12;
            int2 _6252 = int2(_77.get_width(), _77.get_height());
            int _6253 = _6252.x;
            uint4 _6267 = uint4((_77.read(uint2(int2(spvSMod(_6100, _6253), _6100 / _6253)), 0) * 255.0) + float4(0.5));
            int _6218 = in.m_467 + 13;
            int2 _6299 = int2(_77.get_width(), _77.get_height());
            int _6300 = _6299.x;
            uint4 _6314 = uint4((_77.read(uint2(int2(spvSMod(_6218, _6300), _6218 / _6300)), 0) * 255.0) + float4(0.5));
            float4 _6106 = float4(as_type<float>(((_6163.x | (_6163.y << 8u)) | (_6163.z << 16u)) | (_6163.w << 24u)), as_type<float>(((_6210.x | (_6210.y << 8u)) | (_6210.z << 16u)) | (_6210.w << 24u)), as_type<float>(((_6267.x | (_6267.y << 8u)) | (_6267.z << 16u)) | (_6267.w << 24u)), as_type<float>(((_6314.x | (_6314.y << 8u)) | (_6314.z << 16u)) | (_6314.w << 24u)));
            float _18277;
            if (_927)
            {
                float2 _1163 = fast::max(fwidth(_5780), float2(9.9999997473787516355514526367188e-05));
                float2 _1173 = fast::min(_5780 - _6106.xy, _6106.zw - _5780);
                _18277 = fast::clamp((_1173.x / _1163.x) + 0.5, 0.0, 1.0) * fast::clamp((_1173.y / _1163.y) + 0.5, 0.0, 1.0);
            }
            else
            {
                int _1193 = in.m_467 + 14;
                int2 _6370 = int2(_77.get_width(), _77.get_height());
                int _6371 = _6370.x;
                uint4 _6385 = uint4((_77.read(uint2(int2(spvSMod(_1193, _6371), _1193 / _6371)), 0) * 255.0) + float4(0.5));
                int _6336 = in.m_467 + 15;
                int2 _6417 = int2(_77.get_width(), _77.get_height());
                int _6418 = _6417.x;
                uint4 _6432 = uint4((_77.read(uint2(int2(spvSMod(_6336, _6418), _6336 / _6418)), 0) * 255.0) + float4(0.5));
                int _6322 = in.m_467 + 16;
                int2 _6474 = int2(_77.get_width(), _77.get_height());
                int _6475 = _6474.x;
                uint4 _6489 = uint4((_77.read(uint2(int2(spvSMod(_6322, _6475), _6322 / _6475)), 0) * 255.0) + float4(0.5));
                int _6440 = in.m_467 + 17;
                int2 _6521 = int2(_77.get_width(), _77.get_height());
                int _6522 = _6521.x;
                uint4 _6536 = uint4((_77.read(uint2(int2(spvSMod(_6440, _6522), _6440 / _6522)), 0) * 255.0) + float4(0.5));
                float2 _6551 = (_6106.zw - _6106.xy) * 0.5;
                float2 _6557 = _5780 - (_6106.xy + _6551);
                float _18276;
                if (_6557.y < 0.0)
                {
                    _18276 = (_6557.x < 0.0) ? as_type<float>(((_6385.x | (_6385.y << 8u)) | (_6385.z << 16u)) | (_6385.w << 24u)) : as_type<float>(((_6432.x | (_6432.y << 8u)) | (_6432.z << 16u)) | (_6432.w << 24u));
                }
                else
                {
                    _18276 = (_6557.x < 0.0) ? as_type<float>(((_6536.x | (_6536.y << 8u)) | (_6536.z << 16u)) | (_6536.w << 24u)) : as_type<float>(((_6489.x | (_6489.y << 8u)) | (_6489.z << 16u)) | (_6489.w << 24u));
                }
                float2 _6593 = (abs(_6557) - _6551) + float2(_18276);
                float _6606 = (length(fast::max(_6593, float2(0.0))) + fast::min(fast::max(_6593.x, _6593.y), 0.0)) - _18276;
                _18277 = fast::clamp(0.5 - (_6606 / fast::max(fwidth(_6606), 9.9999997473787516355514526367188e-05)), 0.0, 1.0);
            }
            if (_18277 <= 0.0)
            {
                discard_fragment();
            }
            float _18350;
            do
            {
                int _6618 = in.m_467 + 1;
                int2 _6679 = int2(_77.get_width(), _77.get_height());
                int _6680 = _6679.x;
                uint4 _6694 = uint4((_77.read(uint2(int2(spvSMod(_6618, _6680), _6618 / _6680)), 0) * 255.0) + float4(0.5));
                if (int(((_6694.x | (_6694.y << 8u)) | (_6694.z << 16u)) | (_6694.w << 24u)) == 0)
                {
                    _18350 = 1.0;
                    break;
                }
                float _18279;
                _18279 = 0.0;
                bool _18306;
                float _18517;
                bool _18309;
                for (int _18278 = 0; _18278 < 4; _18309 = _18306, _18279 = _18517, _18278++)
                {
                    float2 _6641 = in.m_296 + ((float2(float(_18278 & 1), float(_18278 >> 1)) * 0.5) - float2(0.25));
                    do
                    {
                        int2 _6870 = int2(_77.get_width(), _77.get_height());
                        int _6871 = _6870.x;
                        uint4 _6885 = uint4((_77.read(uint2(int2(spvSMod(_6618, _6871), _6618 / _6871)), 0) * 255.0) + float4(0.5));
                        int _6723 = int(((_6885.x | (_6885.y << 8u)) | (_6885.z << 16u)) | (_6885.w << 24u));
                        bool _18296;
                        bool _18307;
                        int _18280 = _6723;
                        for (;;)
                        {
                            if (_18280 != 0)
                            {
                                int _6730 = _18280 + 2;
                                int2 _6948 = int2(_77.get_width(), _77.get_height());
                                int _6949 = _6948.x;
                                uint4 _6963 = uint4((_77.read(uint2(int2(spvSMod(_6730, _6949), _6730 / _6949)), 0) * 255.0) + float4(0.5));
                                int _6914 = _18280 + 3;
                                int2 _6995 = int2(_77.get_width(), _77.get_height());
                                int _6996 = _6995.x;
                                uint4 _7010 = uint4((_77.read(uint2(int2(spvSMod(_6914, _6996), _6914 / _6996)), 0) * 255.0) + float4(0.5));
                                int _6897 = _18280 + 4;
                                int2 _7052 = int2(_77.get_width(), _77.get_height());
                                int _7053 = _7052.x;
                                uint4 _7067 = uint4((_77.read(uint2(int2(spvSMod(_6897, _7053), _6897 / _7053)), 0) * 255.0) + float4(0.5));
                                int _7018 = _18280 + 5;
                                int2 _7099 = int2(_77.get_width(), _77.get_height());
                                int _7100 = _7099.x;
                                uint4 _7114 = uint4((_77.read(uint2(int2(spvSMod(_7018, _7100), _7018 / _7100)), 0) * 255.0) + float4(0.5));
                                int _6904 = _18280 + 6;
                                int2 _7156 = int2(_77.get_width(), _77.get_height());
                                int _7157 = _7156.x;
                                uint4 _7171 = uint4((_77.read(uint2(int2(spvSMod(_6904, _7157), _6904 / _7157)), 0) * 255.0) + float4(0.5));
                                int _7122 = _18280 + 7;
                                int2 _7203 = int2(_77.get_width(), _77.get_height());
                                int _7204 = _7203.x;
                                uint4 _7218 = uint4((_77.read(uint2(int2(spvSMod(_7122, _7204), _7122 / _7204)), 0) * 255.0) + float4(0.5));
                                float2 _6906 = ((float2(as_type<float>(((_6963.x | (_6963.y << 8u)) | (_6963.z << 16u)) | (_6963.w << 24u)), as_type<float>(((_7010.x | (_7010.y << 8u)) | (_7010.z << 16u)) | (_7010.w << 24u))) * _6641.x) + (float2(as_type<float>(((_7067.x | (_7067.y << 8u)) | (_7067.z << 16u)) | (_7067.w << 24u)), as_type<float>(((_7114.x | (_7114.y << 8u)) | (_7114.z << 16u)) | (_7114.w << 24u))) * _6641.y)) + float2(as_type<float>(((_7171.x | (_7171.y << 8u)) | (_7171.z << 16u)) | (_7171.w << 24u)), as_type<float>(((_7218.x | (_7218.y << 8u)) | (_7218.z << 16u)) | (_7218.w << 24u)));
                                int _6734 = _18280 + 1;
                                int2 _7244 = int2(_77.get_width(), _77.get_height());
                                int _7245 = _7244.x;
                                uint4 _7259 = uint4((_77.read(uint2(int2(spvSMod(_6734, _7245), _6734 / _7245)), 0) * 255.0) + float4(0.5));
                                if (int(((_7259.x | (_7259.y << 8u)) | (_7259.z << 16u)) | (_7259.w << 24u)) == 1)
                                {
                                    int _6740 = _18280 + 9;
                                    int2 _7285 = int2(_77.get_width(), _77.get_height());
                                    int _7286 = _7285.x;
                                    uint4 _7300 = uint4((_77.read(uint2(int2(spvSMod(_6740, _7286), _6740 / _7286)), 0) * 255.0) + float4(0.5));
                                    int _6742 = int(((_7300.x | (_7300.y << 8u)) | (_7300.z << 16u)) | (_7300.w << 24u));
                                    int _6744 = _18280 + 10;
                                    int _18287;
                                    _18287 = 0;
                                    int _18520;
                                    for (int _18285 = _6744; _18285 < (_6744 + (_6742 * 4)); _18287 = _18520, _18285 += 4)
                                    {
                                        int2 _7356 = int2(_77.get_width(), _77.get_height());
                                        int _7357 = _7356.x;
                                        uint4 _7371 = uint4((_77.read(uint2(int2(spvSMod(_18285, _7357), _18285 / _7357)), 0) * 255.0) + float4(0.5));
                                        float _7330 = as_type<float>(((_7371.x | (_7371.y << 8u)) | (_7371.z << 16u)) | (_7371.w << 24u));
                                        int _7322 = _18285 + 1;
                                        int2 _7403 = int2(_77.get_width(), _77.get_height());
                                        int _7404 = _7403.x;
                                        uint4 _7418 = uint4((_77.read(uint2(int2(spvSMod(_7322, _7404), _7322 / _7404)), 0) * 255.0) + float4(0.5));
                                        float _7377 = as_type<float>(((_7418.x | (_7418.y << 8u)) | (_7418.z << 16u)) | (_7418.w << 24u));
                                        int _7308 = _18285 + 2;
                                        int2 _7460 = int2(_77.get_width(), _77.get_height());
                                        int _7461 = _7460.x;
                                        uint4 _7475 = uint4((_77.read(uint2(int2(spvSMod(_7308, _7461), _7308 / _7461)), 0) * 255.0) + float4(0.5));
                                        int _7426 = _18285 + 3;
                                        int2 _7507 = int2(_77.get_width(), _77.get_height());
                                        int _7508 = _7507.x;
                                        uint4 _7522 = uint4((_77.read(uint2(int2(spvSMod(_7426, _7508), _7426 / _7508)), 0) * 255.0) + float4(0.5));
                                        float _7481 = as_type<float>(((_7522.x | (_7522.y << 8u)) | (_7522.z << 16u)) | (_7522.w << 24u));
                                        bool _6767 = (_7377 <= _6906.y) != (_7481 <= _6906.y);
                                        bool _6793;
                                        if (_6767)
                                        {
                                            _6793 = (_7330 + (((_6906.y - _7377) * (as_type<float>(((_7475.x | (_7475.y << 8u)) | (_7475.z << 16u)) | (_7475.w << 24u)) - _7330)) / (_7481 - _7377))) > _6906.x;
                                        }
                                        else
                                        {
                                            _6793 = _6767;
                                        }
                                        if (_6793)
                                        {
                                            _18520 = _18287 + ((_7481 > _7377) ? 1 : (-1));
                                        }
                                        else
                                        {
                                            _18520 = _18287;
                                        }
                                    }
                                    int _6809 = _18280 + 8;
                                    int2 _7548 = int2(_77.get_width(), _77.get_height());
                                    int _7549 = _7548.x;
                                    uint4 _7563 = uint4((_77.read(uint2(int2(spvSMod(_6809, _7549), _6809 / _7549)), 0) * 255.0) + float4(0.5));
                                    bool _18288;
                                    if ((((_7563.x | (_7563.y << 8u)) | (_7563.z << 16u)) | (_7563.w << 24u)) == 0u)
                                    {
                                        _18288 = _18287 == 0;
                                    }
                                    else
                                    {
                                        _18288 = (_18287 & 1) == 0;
                                    }
                                    if (_18288)
                                    {
                                        _18307 = false;
                                        _18296 = true;
                                        break;
                                    }
                                }
                                else
                                {
                                    int _6825 = _18280 + 8;
                                    int2 _7619 = int2(_77.get_width(), _77.get_height());
                                    int _7620 = _7619.x;
                                    uint4 _7634 = uint4((_77.read(uint2(int2(spvSMod(_6825, _7620), _6825 / _7620)), 0) * 255.0) + float4(0.5));
                                    int _7585 = _18280 + 9;
                                    int2 _7666 = int2(_77.get_width(), _77.get_height());
                                    int _7667 = _7666.x;
                                    uint4 _7681 = uint4((_77.read(uint2(int2(spvSMod(_7585, _7667), _7585 / _7667)), 0) * 255.0) + float4(0.5));
                                    int _7571 = _18280 + 10;
                                    int2 _7723 = int2(_77.get_width(), _77.get_height());
                                    int _7724 = _7723.x;
                                    uint4 _7738 = uint4((_77.read(uint2(int2(spvSMod(_7571, _7724), _7571 / _7724)), 0) * 255.0) + float4(0.5));
                                    int _7689 = _18280 + 11;
                                    int2 _7770 = int2(_77.get_width(), _77.get_height());
                                    int _7771 = _7770.x;
                                    uint4 _7785 = uint4((_77.read(uint2(int2(spvSMod(_7689, _7771), _7689 / _7771)), 0) * 255.0) + float4(0.5));
                                    float4 _7577 = float4(as_type<float>(((_7634.x | (_7634.y << 8u)) | (_7634.z << 16u)) | (_7634.w << 24u)), as_type<float>(((_7681.x | (_7681.y << 8u)) | (_7681.z << 16u)) | (_7681.w << 24u)), as_type<float>(((_7738.x | (_7738.y << 8u)) | (_7738.z << 16u)) | (_7738.w << 24u)), as_type<float>(((_7785.x | (_7785.y << 8u)) | (_7785.z << 16u)) | (_7785.w << 24u)));
                                    int _6828 = _18280 + 12;
                                    int2 _7841 = int2(_77.get_width(), _77.get_height());
                                    int _7842 = _7841.x;
                                    uint4 _7856 = uint4((_77.read(uint2(int2(spvSMod(_6828, _7842), _6828 / _7842)), 0) * 255.0) + float4(0.5));
                                    int _7807 = _18280 + 13;
                                    int2 _7888 = int2(_77.get_width(), _77.get_height());
                                    int _7889 = _7888.x;
                                    uint4 _7903 = uint4((_77.read(uint2(int2(spvSMod(_7807, _7889), _7807 / _7889)), 0) * 255.0) + float4(0.5));
                                    int _7793 = _18280 + 14;
                                    int2 _7945 = int2(_77.get_width(), _77.get_height());
                                    int _7946 = _7945.x;
                                    uint4 _7960 = uint4((_77.read(uint2(int2(spvSMod(_7793, _7946), _7793 / _7946)), 0) * 255.0) + float4(0.5));
                                    int _7911 = _18280 + 15;
                                    int2 _7992 = int2(_77.get_width(), _77.get_height());
                                    int _7993 = _7992.x;
                                    uint4 _8007 = uint4((_77.read(uint2(int2(spvSMod(_7911, _7993), _7911 / _7993)), 0) * 255.0) + float4(0.5));
                                    bool _18284;
                                    do
                                    {
                                        bool _8024 = any(_6906 < _7577.xy);
                                        bool _8033;
                                        if (!_8024)
                                        {
                                            _8033 = any(_6906 >= _7577.zw);
                                        }
                                        else
                                        {
                                            _8033 = _8024;
                                        }
                                        if (_8033)
                                        {
                                            _18284 = false;
                                            break;
                                        }
                                        float2 _8041 = (_7577.zw - _7577.xy) * 0.5;
                                        float2 _8047 = _6906 - (_7577.xy + _8041);
                                        float _18283;
                                        if (_8047.y < 0.0)
                                        {
                                            _18283 = (_8047.x < 0.0) ? as_type<float>(((_7856.x | (_7856.y << 8u)) | (_7856.z << 16u)) | (_7856.w << 24u)) : as_type<float>(((_7903.x | (_7903.y << 8u)) | (_7903.z << 16u)) | (_7903.w << 24u));
                                        }
                                        else
                                        {
                                            _18283 = (_8047.x < 0.0) ? as_type<float>(((_8007.x | (_8007.y << 8u)) | (_8007.z << 16u)) | (_8007.w << 24u)) : as_type<float>(((_7960.x | (_7960.y << 8u)) | (_7960.z << 16u)) | (_7960.w << 24u));
                                        }
                                        float2 _8085 = fast::max((abs(_8047) - _8041) + float2(_18283), float2(0.0));
                                        _18284 = dot(_8085, _8085) <= (_18283 * _18283);
                                        break;
                                    } while(false);
                                    if (!_18284)
                                    {
                                        _18307 = false;
                                        _18296 = true;
                                        break;
                                    }
                                }
                                int2 _8120 = int2(_77.get_width(), _77.get_height());
                                int _8121 = _8120.x;
                                uint4 _8135 = uint4((_77.read(uint2(int2(spvSMod(_18280, _8121), _18280 / _8121)), 0) * 255.0) + float4(0.5));
                                _18280 = int(((_8135.x | (_8135.y << 8u)) | (_8135.z << 16u)) | (_8135.w << 24u));
                                continue;
                            }
                            else
                            {
                                _18307 = _18309;
                                _18296 = false;
                                break;
                            }
                        }
                        if (_18296)
                        {
                            _18306 = _18307;
                            break;
                        }
                        _18306 = true;
                        break;
                    } while(false);
                    if (_18306)
                    {
                        _18517 = _18279 + 0.25;
                    }
                    else
                    {
                        _18517 = _18279;
                    }
                }
                _18350 = _18279;
                break;
            } while(false);
            float _1218 = fast::min(_18277, _18350);
            if (_1218 <= 0.0)
            {
                discard_fragment();
            }
            int _1226 = in.m_467 + 2;
            int2 _8161 = int2(_77.get_width(), _77.get_height());
            int _8162 = _8161.x;
            uint4 _8176 = uint4((_77.read(uint2(int2(spvSMod(_1226, _8162), _1226 / _8162)), 0) * 255.0) + float4(0.5));
            int _1229 = int(((_8176.x | (_8176.y << 8u)) | (_8176.z << 16u)) | (_8176.w << 24u));
            float4 _18362;
            do
            {
                int2 _8378 = int2(_77.get_width(), _77.get_height());
                int _8379 = _8378.x;
                uint4 _8393 = uint4((_77.read(uint2(int2(spvSMod(_1229, _8379), _1229 / _8379)), 0) * 255.0) + float4(0.5));
                int _8208 = int(((_8393.x | (_8393.y << 8u)) | (_8393.z << 16u)) | (_8393.w << 24u));
                if (_8208 == 0)
                {
                    int _8213 = _1229 + 1;
                    int2 _8407 = int2(_77.get_width(), _77.get_height());
                    int _8408 = _8407.x;
                    _18362 = float4(uint4((_77.read(uint2(int2(spvSMod(_8213, _8408), _8213 / _8408)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _8218 = _1229 + 1;
                int2 _8464 = int2(_77.get_width(), _77.get_height());
                int _8465 = _8464.x;
                uint4 _8479 = uint4((_77.read(uint2(int2(spvSMod(_8218, _8465), _8218 / _8465)), 0) * 255.0) + float4(0.5));
                int _8430 = _1229 + 2;
                int2 _8511 = int2(_77.get_width(), _77.get_height());
                int _8512 = _8511.x;
                uint4 _8526 = uint4((_77.read(uint2(int2(spvSMod(_8430, _8512), _8430 / _8512)), 0) * 255.0) + float4(0.5));
                float2 _8220 = in.m_296 - float2(as_type<float>(((_8479.x | (_8479.y << 8u)) | (_8479.z << 16u)) | (_8479.w << 24u)), as_type<float>(((_8526.x | (_8526.y << 8u)) | (_8526.z << 16u)) | (_8526.w << 24u)));
                int _8222 = _1229 + 3;
                int2 _8568 = int2(_77.get_width(), _77.get_height());
                int _8569 = _8568.x;
                uint4 _8583 = uint4((_77.read(uint2(int2(spvSMod(_8222, _8569), _8222 / _8569)), 0) * 255.0) + float4(0.5));
                float _8542 = as_type<float>(((_8583.x | (_8583.y << 8u)) | (_8583.z << 16u)) | (_8583.w << 24u));
                int _8534 = _1229 + 4;
                int2 _8615 = int2(_77.get_width(), _77.get_height());
                int _8616 = _8615.x;
                uint4 _8630 = uint4((_77.read(uint2(int2(spvSMod(_8534, _8616), _8534 / _8616)), 0) * 255.0) + float4(0.5));
                float _18351;
                if (_8208 == 1)
                {
                    _18351 = dot(_8220, float2(_8542, as_type<float>(((_8630.x | (_8630.y << 8u)) | (_8630.z << 16u)) | (_8630.w << 24u))));
                }
                else
                {
                    float _18352;
                    if (_8208 == 2)
                    {
                        _18352 = length(_8220) * _8542;
                    }
                    else
                    {
                        _18352 = fract(((precise::atan2(_8220.y, _8220.x) * 0.15915493667125701904296875) + 0.5) - _8542);
                    }
                    _18351 = _18352;
                }
                int _8254 = _1229 + 5;
                int2 _8656 = int2(_77.get_width(), _77.get_height());
                int _8657 = _8656.x;
                uint4 _8671 = uint4((_77.read(uint2(int2(spvSMod(_8254, _8657), _8254 / _8657)), 0) * 255.0) + float4(0.5));
                int _8256 = int(((_8671.x | (_8671.y << 8u)) | (_8671.z << 16u)) | (_8671.w << 24u));
                float _18353;
                if (_8256 == 1)
                {
                    _18353 = fract(_18351);
                }
                else
                {
                    _18353 = _18351;
                }
                float _18354;
                if (_8256 == 2)
                {
                    _18354 = 1.0 - abs(mod(_18353, 2.0) - 1.0);
                }
                else
                {
                    _18354 = _18353;
                }
                int _8273 = _1229 + 6;
                int2 _8697 = int2(_77.get_width(), _77.get_height());
                int _8698 = _8697.x;
                uint4 _8712 = uint4((_77.read(uint2(int2(spvSMod(_8273, _8698), _8273 / _8698)), 0) * 255.0) + float4(0.5));
                int _8275 = int(((_8712.x | (_8712.y << 8u)) | (_8712.z << 16u)) | (_8712.w << 24u));
                int _8277 = _1229 + 7;
                if (_8275 == 0)
                {
                    _18362 = float4(0.0);
                    break;
                }
                if ((_8275 == 1) || (_18354 <= 0.0))
                {
                    int _8289 = _1229 + 8;
                    int2 _8726 = int2(_77.get_width(), _77.get_height());
                    int _8727 = _8726.x;
                    _18362 = float4(uint4((_77.read(uint2(int2(spvSMod(_8289, _8727), _8289 / _8727)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                if (_18354 >= 1.0)
                {
                    int _8299 = (_8277 + (2 * _8275)) - 1;
                    int2 _8755 = int2(_77.get_width(), _77.get_height());
                    int _8756 = _8755.x;
                    _18362 = float4(uint4((_77.read(uint2(int2(spvSMod(_8299, _8756), _8299 / _8756)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _18357;
                _18357 = _8277;
                int _18355 = 1;
                for (;;)
                {
                    bool _8307 = _18355 < (_8275 - 1);
                    bool _8315;
                    if (_8307)
                    {
                        int _8311 = _18357 + 2;
                        int2 _8802 = int2(_77.get_width(), _77.get_height());
                        int _8803 = _8802.x;
                        uint4 _8817 = uint4((_77.read(uint2(int2(spvSMod(_8311, _8803), _8311 / _8803)), 0) * 255.0) + float4(0.5));
                        _8315 = _18354 > as_type<float>(((_8817.x | (_8817.y << 8u)) | (_8817.z << 16u)) | (_8817.w << 24u));
                    }
                    else
                    {
                        _8315 = _8307;
                    }
                    if (_8315)
                    {
                        _18357 += 2;
                        _18355++;
                        continue;
                    }
                    else
                    {
                        break;
                    }
                }
                int2 _8849 = int2(_77.get_width(), _77.get_height());
                int _8850 = _8849.x;
                uint4 _8864 = uint4((_77.read(uint2(int2(spvSMod(_18357, _8850), _18357 / _8850)), 0) * 255.0) + float4(0.5));
                float _8823 = as_type<float>(((_8864.x | (_8864.y << 8u)) | (_8864.z << 16u)) | (_8864.w << 24u));
                int _8326 = _18357 + 2;
                int2 _8896 = int2(_77.get_width(), _77.get_height());
                int _8897 = _8896.x;
                uint4 _8911 = uint4((_77.read(uint2(int2(spvSMod(_8326, _8897), _8326 / _8897)), 0) * 255.0) + float4(0.5));
                float _8870 = as_type<float>(((_8911.x | (_8911.y << 8u)) | (_8911.z << 16u)) | (_8911.w << 24u));
                int _8329 = _18357 + 1;
                int2 _8925 = int2(_77.get_width(), _77.get_height());
                int _8926 = _8925.x;
                int _8332 = _18357 + 3;
                int2 _8954 = int2(_77.get_width(), _77.get_height());
                int _8955 = _8954.x;
                float _18360;
                if (_8870 > _8823)
                {
                    _18360 = fast::clamp((_18354 - _8823) / (_8870 - _8823), 0.0, 1.0);
                }
                else
                {
                    _18360 = 0.0;
                }
                _18362 = mix(float4(uint4((_77.read(uint2(int2(spvSMod(_8329, _8926), _8329 / _8926)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_77.read(uint2(int2(spvSMod(_8332, _8955), _8332 / _8955)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_18360));
                break;
            } while(false);
            int _1237 = in.m_467 + 3;
            int2 _9001 = int2(_77.get_width(), _77.get_height());
            int _9002 = _9001.x;
            uint4 _9016 = uint4((_77.read(uint2(int2(spvSMod(_1237, _9002), _1237 / _9002)), 0) * 255.0) + float4(0.5));
            out.m_1014 = float4(_18362.xyz, (_18362.w * as_type<float>(((_9016.x | (_9016.y << 8u)) | (_9016.z << 16u)) | (_9016.w << 24u))) * _1218);
            break;
        }
        bool _1249 = _925 == 4;
        bool _1251 = _925 == 5;
        bool _1255 = (_1249 || _1251) || (_925 == 6);
        if (_1255)
        {
            int _1260 = in.m_467 + 4;
            int2 _9079 = int2(_77.get_width(), _77.get_height());
            int _9080 = _9079.x;
            uint4 _9094 = uint4((_77.read(uint2(int2(spvSMod(_1260, _9080), _1260 / _9080)), 0) * 255.0) + float4(0.5));
            int _9045 = in.m_467 + 5;
            int2 _9126 = int2(_77.get_width(), _77.get_height());
            int _9127 = _9126.x;
            uint4 _9141 = uint4((_77.read(uint2(int2(spvSMod(_9045, _9127), _9045 / _9127)), 0) * 255.0) + float4(0.5));
            int _9028 = in.m_467 + 6;
            int2 _9183 = int2(_77.get_width(), _77.get_height());
            int _9184 = _9183.x;
            uint4 _9198 = uint4((_77.read(uint2(int2(spvSMod(_9028, _9184), _9028 / _9184)), 0) * 255.0) + float4(0.5));
            int _9149 = in.m_467 + 7;
            int2 _9230 = int2(_77.get_width(), _77.get_height());
            int _9231 = _9230.x;
            uint4 _9245 = uint4((_77.read(uint2(int2(spvSMod(_9149, _9231), _9149 / _9231)), 0) * 255.0) + float4(0.5));
            int _9035 = in.m_467 + 8;
            int2 _9287 = int2(_77.get_width(), _77.get_height());
            int _9288 = _9287.x;
            uint4 _9302 = uint4((_77.read(uint2(int2(spvSMod(_9035, _9288), _9035 / _9288)), 0) * 255.0) + float4(0.5));
            int _9253 = in.m_467 + 9;
            int2 _9334 = int2(_77.get_width(), _77.get_height());
            int _9335 = _9334.x;
            uint4 _9349 = uint4((_77.read(uint2(int2(spvSMod(_9253, _9335), _9253 / _9335)), 0) * 255.0) + float4(0.5));
            float2 _9037 = ((float2(as_type<float>(((_9094.x | (_9094.y << 8u)) | (_9094.z << 16u)) | (_9094.w << 24u)), as_type<float>(((_9141.x | (_9141.y << 8u)) | (_9141.z << 16u)) | (_9141.w << 24u))) * in.m_296.x) + (float2(as_type<float>(((_9198.x | (_9198.y << 8u)) | (_9198.z << 16u)) | (_9198.w << 24u)), as_type<float>(((_9245.x | (_9245.y << 8u)) | (_9245.z << 16u)) | (_9245.w << 24u))) * in.m_296.y)) + float2(as_type<float>(((_9302.x | (_9302.y << 8u)) | (_9302.z << 16u)) | (_9302.w << 24u)), as_type<float>(((_9349.x | (_9349.y << 8u)) | (_9349.z << 16u)) | (_9349.w << 24u)));
            int2 _9405 = int2(_77.get_width(), _77.get_height());
            int _9406 = _9405.x;
            uint4 _9420 = uint4((_77.read(uint2(int2(spvSMod(_1020, _9406), _1020 / _9406)), 0) * 255.0) + float4(0.5));
            int _9371 = in.m_467 + 11;
            int2 _9452 = int2(_77.get_width(), _77.get_height());
            int _9453 = _9452.x;
            uint4 _9467 = uint4((_77.read(uint2(int2(spvSMod(_9371, _9453), _9371 / _9453)), 0) * 255.0) + float4(0.5));
            int _9357 = in.m_467 + 12;
            int2 _9509 = int2(_77.get_width(), _77.get_height());
            int _9510 = _9509.x;
            uint4 _9524 = uint4((_77.read(uint2(int2(spvSMod(_9357, _9510), _9357 / _9510)), 0) * 255.0) + float4(0.5));
            int _9475 = in.m_467 + 13;
            int2 _9556 = int2(_77.get_width(), _77.get_height());
            int _9557 = _9556.x;
            uint4 _9571 = uint4((_77.read(uint2(int2(spvSMod(_9475, _9557), _9475 / _9557)), 0) * 255.0) + float4(0.5));
            float4 _9363 = float4(as_type<float>(((_9420.x | (_9420.y << 8u)) | (_9420.z << 16u)) | (_9420.w << 24u)), as_type<float>(((_9467.x | (_9467.y << 8u)) | (_9467.z << 16u)) | (_9467.w << 24u)), as_type<float>(((_9524.x | (_9524.y << 8u)) | (_9524.z << 16u)) | (_9524.w << 24u)), as_type<float>(((_9571.x | (_9571.y << 8u)) | (_9571.z << 16u)) | (_9571.w << 24u)));
            float2 _1271 = fwidth(_9037);
            float2 _1272 = fast::max(_1271, float2(9.9999997473787516355514526367188e-05));
            float2 _1277 = _9037 - _9363.xy;
            float2 _1282 = fast::min(_1277, _9363.zw - _9037);
            float _1298 = fast::clamp((_1282.x / _1272.x) + 0.5, 0.0, 1.0) * fast::clamp((_1282.y / _1272.y) + 0.5, 0.0, 1.0);
            if (_1298 <= 0.0)
            {
                discard_fragment();
            }
            float _18251;
            do
            {
                int _9583 = in.m_467 + 1;
                int2 _9644 = int2(_77.get_width(), _77.get_height());
                int _9645 = _9644.x;
                uint4 _9659 = uint4((_77.read(uint2(int2(spvSMod(_9583, _9645), _9583 / _9645)), 0) * 255.0) + float4(0.5));
                if (int(((_9659.x | (_9659.y << 8u)) | (_9659.z << 16u)) | (_9659.w << 24u)) == 0)
                {
                    _18251 = 1.0;
                    break;
                }
                float _18184;
                _18184 = 0.0;
                bool _18211;
                float _18504;
                bool _18214;
                for (int _18183 = 0; _18183 < 4; _18214 = _18211, _18184 = _18504, _18183++)
                {
                    float2 _9606 = in.m_296 + ((float2(float(_18183 & 1), float(_18183 >> 1)) * 0.5) - float2(0.25));
                    do
                    {
                        int2 _9835 = int2(_77.get_width(), _77.get_height());
                        int _9836 = _9835.x;
                        uint4 _9850 = uint4((_77.read(uint2(int2(spvSMod(_9583, _9836), _9583 / _9836)), 0) * 255.0) + float4(0.5));
                        int _9688 = int(((_9850.x | (_9850.y << 8u)) | (_9850.z << 16u)) | (_9850.w << 24u));
                        bool _18201;
                        bool _18212;
                        int _18185 = _9688;
                        for (;;)
                        {
                            if (_18185 != 0)
                            {
                                int _9695 = _18185 + 2;
                                int2 _9913 = int2(_77.get_width(), _77.get_height());
                                int _9914 = _9913.x;
                                uint4 _9928 = uint4((_77.read(uint2(int2(spvSMod(_9695, _9914), _9695 / _9914)), 0) * 255.0) + float4(0.5));
                                int _9879 = _18185 + 3;
                                int2 _9960 = int2(_77.get_width(), _77.get_height());
                                int _9961 = _9960.x;
                                uint4 _9975 = uint4((_77.read(uint2(int2(spvSMod(_9879, _9961), _9879 / _9961)), 0) * 255.0) + float4(0.5));
                                int _9862 = _18185 + 4;
                                int2 _10017 = int2(_77.get_width(), _77.get_height());
                                int _10018 = _10017.x;
                                uint4 _10032 = uint4((_77.read(uint2(int2(spvSMod(_9862, _10018), _9862 / _10018)), 0) * 255.0) + float4(0.5));
                                int _9983 = _18185 + 5;
                                int2 _10064 = int2(_77.get_width(), _77.get_height());
                                int _10065 = _10064.x;
                                uint4 _10079 = uint4((_77.read(uint2(int2(spvSMod(_9983, _10065), _9983 / _10065)), 0) * 255.0) + float4(0.5));
                                int _9869 = _18185 + 6;
                                int2 _10121 = int2(_77.get_width(), _77.get_height());
                                int _10122 = _10121.x;
                                uint4 _10136 = uint4((_77.read(uint2(int2(spvSMod(_9869, _10122), _9869 / _10122)), 0) * 255.0) + float4(0.5));
                                int _10087 = _18185 + 7;
                                int2 _10168 = int2(_77.get_width(), _77.get_height());
                                int _10169 = _10168.x;
                                uint4 _10183 = uint4((_77.read(uint2(int2(spvSMod(_10087, _10169), _10087 / _10169)), 0) * 255.0) + float4(0.5));
                                float2 _9871 = ((float2(as_type<float>(((_9928.x | (_9928.y << 8u)) | (_9928.z << 16u)) | (_9928.w << 24u)), as_type<float>(((_9975.x | (_9975.y << 8u)) | (_9975.z << 16u)) | (_9975.w << 24u))) * _9606.x) + (float2(as_type<float>(((_10032.x | (_10032.y << 8u)) | (_10032.z << 16u)) | (_10032.w << 24u)), as_type<float>(((_10079.x | (_10079.y << 8u)) | (_10079.z << 16u)) | (_10079.w << 24u))) * _9606.y)) + float2(as_type<float>(((_10136.x | (_10136.y << 8u)) | (_10136.z << 16u)) | (_10136.w << 24u)), as_type<float>(((_10183.x | (_10183.y << 8u)) | (_10183.z << 16u)) | (_10183.w << 24u)));
                                int _9699 = _18185 + 1;
                                int2 _10209 = int2(_77.get_width(), _77.get_height());
                                int _10210 = _10209.x;
                                uint4 _10224 = uint4((_77.read(uint2(int2(spvSMod(_9699, _10210), _9699 / _10210)), 0) * 255.0) + float4(0.5));
                                if (int(((_10224.x | (_10224.y << 8u)) | (_10224.z << 16u)) | (_10224.w << 24u)) == 1)
                                {
                                    int _9705 = _18185 + 9;
                                    int2 _10250 = int2(_77.get_width(), _77.get_height());
                                    int _10251 = _10250.x;
                                    uint4 _10265 = uint4((_77.read(uint2(int2(spvSMod(_9705, _10251), _9705 / _10251)), 0) * 255.0) + float4(0.5));
                                    int _9707 = int(((_10265.x | (_10265.y << 8u)) | (_10265.z << 16u)) | (_10265.w << 24u));
                                    int _9709 = _18185 + 10;
                                    int _18192;
                                    _18192 = 0;
                                    int _18507;
                                    for (int _18190 = _9709; _18190 < (_9709 + (_9707 * 4)); _18192 = _18507, _18190 += 4)
                                    {
                                        int2 _10321 = int2(_77.get_width(), _77.get_height());
                                        int _10322 = _10321.x;
                                        uint4 _10336 = uint4((_77.read(uint2(int2(spvSMod(_18190, _10322), _18190 / _10322)), 0) * 255.0) + float4(0.5));
                                        float _10295 = as_type<float>(((_10336.x | (_10336.y << 8u)) | (_10336.z << 16u)) | (_10336.w << 24u));
                                        int _10287 = _18190 + 1;
                                        int2 _10368 = int2(_77.get_width(), _77.get_height());
                                        int _10369 = _10368.x;
                                        uint4 _10383 = uint4((_77.read(uint2(int2(spvSMod(_10287, _10369), _10287 / _10369)), 0) * 255.0) + float4(0.5));
                                        float _10342 = as_type<float>(((_10383.x | (_10383.y << 8u)) | (_10383.z << 16u)) | (_10383.w << 24u));
                                        int _10273 = _18190 + 2;
                                        int2 _10425 = int2(_77.get_width(), _77.get_height());
                                        int _10426 = _10425.x;
                                        uint4 _10440 = uint4((_77.read(uint2(int2(spvSMod(_10273, _10426), _10273 / _10426)), 0) * 255.0) + float4(0.5));
                                        int _10391 = _18190 + 3;
                                        int2 _10472 = int2(_77.get_width(), _77.get_height());
                                        int _10473 = _10472.x;
                                        uint4 _10487 = uint4((_77.read(uint2(int2(spvSMod(_10391, _10473), _10391 / _10473)), 0) * 255.0) + float4(0.5));
                                        float _10446 = as_type<float>(((_10487.x | (_10487.y << 8u)) | (_10487.z << 16u)) | (_10487.w << 24u));
                                        bool _9732 = (_10342 <= _9871.y) != (_10446 <= _9871.y);
                                        bool _9758;
                                        if (_9732)
                                        {
                                            _9758 = (_10295 + (((_9871.y - _10342) * (as_type<float>(((_10440.x | (_10440.y << 8u)) | (_10440.z << 16u)) | (_10440.w << 24u)) - _10295)) / (_10446 - _10342))) > _9871.x;
                                        }
                                        else
                                        {
                                            _9758 = _9732;
                                        }
                                        if (_9758)
                                        {
                                            _18507 = _18192 + ((_10446 > _10342) ? 1 : (-1));
                                        }
                                        else
                                        {
                                            _18507 = _18192;
                                        }
                                    }
                                    int _9774 = _18185 + 8;
                                    int2 _10513 = int2(_77.get_width(), _77.get_height());
                                    int _10514 = _10513.x;
                                    uint4 _10528 = uint4((_77.read(uint2(int2(spvSMod(_9774, _10514), _9774 / _10514)), 0) * 255.0) + float4(0.5));
                                    bool _18193;
                                    if ((((_10528.x | (_10528.y << 8u)) | (_10528.z << 16u)) | (_10528.w << 24u)) == 0u)
                                    {
                                        _18193 = _18192 == 0;
                                    }
                                    else
                                    {
                                        _18193 = (_18192 & 1) == 0;
                                    }
                                    if (_18193)
                                    {
                                        _18212 = false;
                                        _18201 = true;
                                        break;
                                    }
                                }
                                else
                                {
                                    int _9790 = _18185 + 8;
                                    int2 _10584 = int2(_77.get_width(), _77.get_height());
                                    int _10585 = _10584.x;
                                    uint4 _10599 = uint4((_77.read(uint2(int2(spvSMod(_9790, _10585), _9790 / _10585)), 0) * 255.0) + float4(0.5));
                                    int _10550 = _18185 + 9;
                                    int2 _10631 = int2(_77.get_width(), _77.get_height());
                                    int _10632 = _10631.x;
                                    uint4 _10646 = uint4((_77.read(uint2(int2(spvSMod(_10550, _10632), _10550 / _10632)), 0) * 255.0) + float4(0.5));
                                    int _10536 = _18185 + 10;
                                    int2 _10688 = int2(_77.get_width(), _77.get_height());
                                    int _10689 = _10688.x;
                                    uint4 _10703 = uint4((_77.read(uint2(int2(spvSMod(_10536, _10689), _10536 / _10689)), 0) * 255.0) + float4(0.5));
                                    int _10654 = _18185 + 11;
                                    int2 _10735 = int2(_77.get_width(), _77.get_height());
                                    int _10736 = _10735.x;
                                    uint4 _10750 = uint4((_77.read(uint2(int2(spvSMod(_10654, _10736), _10654 / _10736)), 0) * 255.0) + float4(0.5));
                                    float4 _10542 = float4(as_type<float>(((_10599.x | (_10599.y << 8u)) | (_10599.z << 16u)) | (_10599.w << 24u)), as_type<float>(((_10646.x | (_10646.y << 8u)) | (_10646.z << 16u)) | (_10646.w << 24u)), as_type<float>(((_10703.x | (_10703.y << 8u)) | (_10703.z << 16u)) | (_10703.w << 24u)), as_type<float>(((_10750.x | (_10750.y << 8u)) | (_10750.z << 16u)) | (_10750.w << 24u)));
                                    int _9793 = _18185 + 12;
                                    int2 _10806 = int2(_77.get_width(), _77.get_height());
                                    int _10807 = _10806.x;
                                    uint4 _10821 = uint4((_77.read(uint2(int2(spvSMod(_9793, _10807), _9793 / _10807)), 0) * 255.0) + float4(0.5));
                                    int _10772 = _18185 + 13;
                                    int2 _10853 = int2(_77.get_width(), _77.get_height());
                                    int _10854 = _10853.x;
                                    uint4 _10868 = uint4((_77.read(uint2(int2(spvSMod(_10772, _10854), _10772 / _10854)), 0) * 255.0) + float4(0.5));
                                    int _10758 = _18185 + 14;
                                    int2 _10910 = int2(_77.get_width(), _77.get_height());
                                    int _10911 = _10910.x;
                                    uint4 _10925 = uint4((_77.read(uint2(int2(spvSMod(_10758, _10911), _10758 / _10911)), 0) * 255.0) + float4(0.5));
                                    int _10876 = _18185 + 15;
                                    int2 _10957 = int2(_77.get_width(), _77.get_height());
                                    int _10958 = _10957.x;
                                    uint4 _10972 = uint4((_77.read(uint2(int2(spvSMod(_10876, _10958), _10876 / _10958)), 0) * 255.0) + float4(0.5));
                                    bool _18189;
                                    do
                                    {
                                        bool _10989 = any(_9871 < _10542.xy);
                                        bool _10998;
                                        if (!_10989)
                                        {
                                            _10998 = any(_9871 >= _10542.zw);
                                        }
                                        else
                                        {
                                            _10998 = _10989;
                                        }
                                        if (_10998)
                                        {
                                            _18189 = false;
                                            break;
                                        }
                                        float2 _11006 = (_10542.zw - _10542.xy) * 0.5;
                                        float2 _11012 = _9871 - (_10542.xy + _11006);
                                        float _18188;
                                        if (_11012.y < 0.0)
                                        {
                                            _18188 = (_11012.x < 0.0) ? as_type<float>(((_10821.x | (_10821.y << 8u)) | (_10821.z << 16u)) | (_10821.w << 24u)) : as_type<float>(((_10868.x | (_10868.y << 8u)) | (_10868.z << 16u)) | (_10868.w << 24u));
                                        }
                                        else
                                        {
                                            _18188 = (_11012.x < 0.0) ? as_type<float>(((_10972.x | (_10972.y << 8u)) | (_10972.z << 16u)) | (_10972.w << 24u)) : as_type<float>(((_10925.x | (_10925.y << 8u)) | (_10925.z << 16u)) | (_10925.w << 24u));
                                        }
                                        float2 _11050 = fast::max((abs(_11012) - _11006) + float2(_18188), float2(0.0));
                                        _18189 = dot(_11050, _11050) <= (_18188 * _18188);
                                        break;
                                    } while(false);
                                    if (!_18189)
                                    {
                                        _18212 = false;
                                        _18201 = true;
                                        break;
                                    }
                                }
                                int2 _11085 = int2(_77.get_width(), _77.get_height());
                                int _11086 = _11085.x;
                                uint4 _11100 = uint4((_77.read(uint2(int2(spvSMod(_18185, _11086), _18185 / _11086)), 0) * 255.0) + float4(0.5));
                                _18185 = int(((_11100.x | (_11100.y << 8u)) | (_11100.z << 16u)) | (_11100.w << 24u));
                                continue;
                            }
                            else
                            {
                                _18212 = _18214;
                                _18201 = false;
                                break;
                            }
                        }
                        if (_18201)
                        {
                            _18211 = _18212;
                            break;
                        }
                        _18211 = true;
                        break;
                    } while(false);
                    if (_18211)
                    {
                        _18504 = _18184 + 0.25;
                    }
                    else
                    {
                        _18504 = _18184;
                    }
                }
                _18251 = _18184;
                break;
            } while(false);
            float _1308 = fast::min(_1298, _18251);
            if (_1308 <= 0.0)
            {
                discard_fragment();
            }
            int _1316 = in.m_467 + 2;
            int2 _11126 = int2(_77.get_width(), _77.get_height());
            int _11127 = _11126.x;
            uint4 _11141 = uint4((_77.read(uint2(int2(spvSMod(_1316, _11127), _1316 / _11127)), 0) * 255.0) + float4(0.5));
            int _1319 = int(((_11141.x | (_11141.y << 8u)) | (_11141.z << 16u)) | (_11141.w << 24u));
            float4 _18263;
            do
            {
                int2 _11343 = int2(_77.get_width(), _77.get_height());
                int _11344 = _11343.x;
                uint4 _11358 = uint4((_77.read(uint2(int2(spvSMod(_1319, _11344), _1319 / _11344)), 0) * 255.0) + float4(0.5));
                int _11173 = int(((_11358.x | (_11358.y << 8u)) | (_11358.z << 16u)) | (_11358.w << 24u));
                if (_11173 == 0)
                {
                    int _11178 = _1319 + 1;
                    int2 _11372 = int2(_77.get_width(), _77.get_height());
                    int _11373 = _11372.x;
                    _18263 = float4(uint4((_77.read(uint2(int2(spvSMod(_11178, _11373), _11178 / _11373)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _11183 = _1319 + 1;
                int2 _11429 = int2(_77.get_width(), _77.get_height());
                int _11430 = _11429.x;
                uint4 _11444 = uint4((_77.read(uint2(int2(spvSMod(_11183, _11430), _11183 / _11430)), 0) * 255.0) + float4(0.5));
                int _11395 = _1319 + 2;
                int2 _11476 = int2(_77.get_width(), _77.get_height());
                int _11477 = _11476.x;
                uint4 _11491 = uint4((_77.read(uint2(int2(spvSMod(_11395, _11477), _11395 / _11477)), 0) * 255.0) + float4(0.5));
                float2 _11185 = in.m_296 - float2(as_type<float>(((_11444.x | (_11444.y << 8u)) | (_11444.z << 16u)) | (_11444.w << 24u)), as_type<float>(((_11491.x | (_11491.y << 8u)) | (_11491.z << 16u)) | (_11491.w << 24u)));
                int _11187 = _1319 + 3;
                int2 _11533 = int2(_77.get_width(), _77.get_height());
                int _11534 = _11533.x;
                uint4 _11548 = uint4((_77.read(uint2(int2(spvSMod(_11187, _11534), _11187 / _11534)), 0) * 255.0) + float4(0.5));
                float _11507 = as_type<float>(((_11548.x | (_11548.y << 8u)) | (_11548.z << 16u)) | (_11548.w << 24u));
                int _11499 = _1319 + 4;
                int2 _11580 = int2(_77.get_width(), _77.get_height());
                int _11581 = _11580.x;
                uint4 _11595 = uint4((_77.read(uint2(int2(spvSMod(_11499, _11581), _11499 / _11581)), 0) * 255.0) + float4(0.5));
                float _18252;
                if (_11173 == 1)
                {
                    _18252 = dot(_11185, float2(_11507, as_type<float>(((_11595.x | (_11595.y << 8u)) | (_11595.z << 16u)) | (_11595.w << 24u))));
                }
                else
                {
                    float _18253;
                    if (_11173 == 2)
                    {
                        _18253 = length(_11185) * _11507;
                    }
                    else
                    {
                        _18253 = fract(((precise::atan2(_11185.y, _11185.x) * 0.15915493667125701904296875) + 0.5) - _11507);
                    }
                    _18252 = _18253;
                }
                int _11219 = _1319 + 5;
                int2 _11621 = int2(_77.get_width(), _77.get_height());
                int _11622 = _11621.x;
                uint4 _11636 = uint4((_77.read(uint2(int2(spvSMod(_11219, _11622), _11219 / _11622)), 0) * 255.0) + float4(0.5));
                int _11221 = int(((_11636.x | (_11636.y << 8u)) | (_11636.z << 16u)) | (_11636.w << 24u));
                float _18254;
                if (_11221 == 1)
                {
                    _18254 = fract(_18252);
                }
                else
                {
                    _18254 = _18252;
                }
                float _18255;
                if (_11221 == 2)
                {
                    _18255 = 1.0 - abs(mod(_18254, 2.0) - 1.0);
                }
                else
                {
                    _18255 = _18254;
                }
                int _11238 = _1319 + 6;
                int2 _11662 = int2(_77.get_width(), _77.get_height());
                int _11663 = _11662.x;
                uint4 _11677 = uint4((_77.read(uint2(int2(spvSMod(_11238, _11663), _11238 / _11663)), 0) * 255.0) + float4(0.5));
                int _11240 = int(((_11677.x | (_11677.y << 8u)) | (_11677.z << 16u)) | (_11677.w << 24u));
                int _11242 = _1319 + 7;
                if (_11240 == 0)
                {
                    _18263 = float4(0.0);
                    break;
                }
                if ((_11240 == 1) || (_18255 <= 0.0))
                {
                    int _11254 = _1319 + 8;
                    int2 _11691 = int2(_77.get_width(), _77.get_height());
                    int _11692 = _11691.x;
                    _18263 = float4(uint4((_77.read(uint2(int2(spvSMod(_11254, _11692), _11254 / _11692)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                if (_18255 >= 1.0)
                {
                    int _11264 = (_11242 + (2 * _11240)) - 1;
                    int2 _11720 = int2(_77.get_width(), _77.get_height());
                    int _11721 = _11720.x;
                    _18263 = float4(uint4((_77.read(uint2(int2(spvSMod(_11264, _11721), _11264 / _11721)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    break;
                }
                int _18258;
                _18258 = _11242;
                int _18256 = 1;
                for (;;)
                {
                    bool _11272 = _18256 < (_11240 - 1);
                    bool _11280;
                    if (_11272)
                    {
                        int _11276 = _18258 + 2;
                        int2 _11767 = int2(_77.get_width(), _77.get_height());
                        int _11768 = _11767.x;
                        uint4 _11782 = uint4((_77.read(uint2(int2(spvSMod(_11276, _11768), _11276 / _11768)), 0) * 255.0) + float4(0.5));
                        _11280 = _18255 > as_type<float>(((_11782.x | (_11782.y << 8u)) | (_11782.z << 16u)) | (_11782.w << 24u));
                    }
                    else
                    {
                        _11280 = _11272;
                    }
                    if (_11280)
                    {
                        _18258 += 2;
                        _18256++;
                        continue;
                    }
                    else
                    {
                        break;
                    }
                }
                int2 _11814 = int2(_77.get_width(), _77.get_height());
                int _11815 = _11814.x;
                uint4 _11829 = uint4((_77.read(uint2(int2(spvSMod(_18258, _11815), _18258 / _11815)), 0) * 255.0) + float4(0.5));
                float _11788 = as_type<float>(((_11829.x | (_11829.y << 8u)) | (_11829.z << 16u)) | (_11829.w << 24u));
                int _11291 = _18258 + 2;
                int2 _11861 = int2(_77.get_width(), _77.get_height());
                int _11862 = _11861.x;
                uint4 _11876 = uint4((_77.read(uint2(int2(spvSMod(_11291, _11862), _11291 / _11862)), 0) * 255.0) + float4(0.5));
                float _11835 = as_type<float>(((_11876.x | (_11876.y << 8u)) | (_11876.z << 16u)) | (_11876.w << 24u));
                int _11294 = _18258 + 1;
                int2 _11890 = int2(_77.get_width(), _77.get_height());
                int _11891 = _11890.x;
                int _11297 = _18258 + 3;
                int2 _11919 = int2(_77.get_width(), _77.get_height());
                int _11920 = _11919.x;
                float _18261;
                if (_11835 > _11788)
                {
                    _18261 = fast::clamp((_18255 - _11788) / (_11835 - _11788), 0.0, 1.0);
                }
                else
                {
                    _18261 = 0.0;
                }
                _18263 = mix(float4(uint4((_77.read(uint2(int2(spvSMod(_11294, _11891), _11294 / _11891)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_77.read(uint2(int2(spvSMod(_11297, _11920), _11297 / _11920)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_18261));
                break;
            } while(false);
            int _1324 = in.m_467 + 14;
            int2 _11990 = int2(_77.get_width(), _77.get_height());
            int _11991 = _11990.x;
            uint4 _12005 = uint4((_77.read(uint2(int2(spvSMod(_1324, _11991), _1324 / _11991)), 0) * 255.0) + float4(0.5));
            int _11956 = in.m_467 + 15;
            int2 _12037 = int2(_77.get_width(), _77.get_height());
            int _12038 = _12037.x;
            uint4 _12052 = uint4((_77.read(uint2(int2(spvSMod(_11956, _12038), _11956 / _12038)), 0) * 255.0) + float4(0.5));
            int _11942 = in.m_467 + 16;
            int2 _12094 = int2(_77.get_width(), _77.get_height());
            int _12095 = _12094.x;
            uint4 _12109 = uint4((_77.read(uint2(int2(spvSMod(_11942, _12095), _11942 / _12095)), 0) * 255.0) + float4(0.5));
            int _12060 = in.m_467 + 17;
            int2 _12141 = int2(_77.get_width(), _77.get_height());
            int _12142 = _12141.x;
            uint4 _12156 = uint4((_77.read(uint2(int2(spvSMod(_12060, _12142), _12060 / _12142)), 0) * 255.0) + float4(0.5));
            float4 _11948 = float4(as_type<float>(((_12005.x | (_12005.y << 8u)) | (_12005.z << 16u)) | (_12005.w << 24u)), as_type<float>(((_12052.x | (_12052.y << 8u)) | (_12052.z << 16u)) | (_12052.w << 24u)), as_type<float>(((_12109.x | (_12109.y << 8u)) | (_12109.z << 16u)) | (_12109.w << 24u)), as_type<float>(((_12156.x | (_12156.y << 8u)) | (_12156.z << 16u)) | (_12156.w << 24u)));
            float4 _1347 = _1339.sample(_1339Smplr, mix(_11948.xy, _11948.zw, _1277 / (_9363.zw - _9363.xy)));
            float4 _18272;
            if (_1249)
            {
                _18272 = _18263 * _1347;
            }
            else
            {
                if (!_1251)
                {
                    int _1369 = in.m_467 + 3;
                    int2 _12188 = int2(_77.get_width(), _77.get_height());
                    int _12189 = _12188.x;
                    uint4 _12203 = uint4((_77.read(uint2(int2(spvSMod(_1369, _12189), _1369 / _12189)), 0) * 255.0) + float4(0.5));
                    float _1373 = as_type<float>(((_12203.x | (_12203.y << 8u)) | (_12203.z << 16u)) | (_12203.w << 24u)) * _1308;
                    out.m_1014 = float4((_18263.xyz * _1347.xyz) * _1373, (_18263.w * _1347.w) * _1373);
                    break;
                }
                float4 _17681 = _18263;
                _17681.w = _18263.w * _1347.w;
                _18272 = _17681;
            }
            int _1398 = in.m_467 + 3;
            int2 _12235 = int2(_77.get_width(), _77.get_height());
            int _12236 = _12235.x;
            uint4 _12250 = uint4((_77.read(uint2(int2(spvSMod(_1398, _12236), _1398 / _12236)), 0) * 255.0) + float4(0.5));
            out.m_1014 = float4(_18272.xyz, (_18272.w * as_type<float>(((_12250.x | (_12250.y << 8u)) | (_12250.z << 16u)) | (_12250.w << 24u))) * _1308);
            break;
        }
        float _18044;
        _18044 = 0.0;
        bool _18095;
        float _18474;
        bool _18098;
        for (int _18043 = 0; _18043 < 4; _18098 = _18095, _18044 = _18474, _18043++)
        {
            float2 _1431 = in.m_296 + ((float2(float(_18043 & 1), float(_18043 >> 1)) * 0.5) - float2(0.25));
            bool _18124;
            do
            {
                do
                {
                    int _12465 = in.m_467 + 1;
                    int2 _12614 = int2(_77.get_width(), _77.get_height());
                    int _12615 = _12614.x;
                    uint4 _12629 = uint4((_77.read(uint2(int2(spvSMod(_12465, _12615), _12465 / _12615)), 0) * 255.0) + float4(0.5));
                    int _12467 = int(((_12629.x | (_12629.y << 8u)) | (_12629.z << 16u)) | (_12629.w << 24u));
                    bool _18085;
                    bool _18096;
                    int _18069 = _12467;
                    for (;;)
                    {
                        if (_18069 != 0)
                        {
                            int _12474 = _18069 + 2;
                            int2 _12692 = int2(_77.get_width(), _77.get_height());
                            int _12693 = _12692.x;
                            uint4 _12707 = uint4((_77.read(uint2(int2(spvSMod(_12474, _12693), _12474 / _12693)), 0) * 255.0) + float4(0.5));
                            int _12658 = _18069 + 3;
                            int2 _12739 = int2(_77.get_width(), _77.get_height());
                            int _12740 = _12739.x;
                            uint4 _12754 = uint4((_77.read(uint2(int2(spvSMod(_12658, _12740), _12658 / _12740)), 0) * 255.0) + float4(0.5));
                            int _12641 = _18069 + 4;
                            int2 _12796 = int2(_77.get_width(), _77.get_height());
                            int _12797 = _12796.x;
                            uint4 _12811 = uint4((_77.read(uint2(int2(spvSMod(_12641, _12797), _12641 / _12797)), 0) * 255.0) + float4(0.5));
                            int _12762 = _18069 + 5;
                            int2 _12843 = int2(_77.get_width(), _77.get_height());
                            int _12844 = _12843.x;
                            uint4 _12858 = uint4((_77.read(uint2(int2(spvSMod(_12762, _12844), _12762 / _12844)), 0) * 255.0) + float4(0.5));
                            int _12648 = _18069 + 6;
                            int2 _12900 = int2(_77.get_width(), _77.get_height());
                            int _12901 = _12900.x;
                            uint4 _12915 = uint4((_77.read(uint2(int2(spvSMod(_12648, _12901), _12648 / _12901)), 0) * 255.0) + float4(0.5));
                            int _12866 = _18069 + 7;
                            int2 _12947 = int2(_77.get_width(), _77.get_height());
                            int _12948 = _12947.x;
                            uint4 _12962 = uint4((_77.read(uint2(int2(spvSMod(_12866, _12948), _12866 / _12948)), 0) * 255.0) + float4(0.5));
                            float2 _12650 = ((float2(as_type<float>(((_12707.x | (_12707.y << 8u)) | (_12707.z << 16u)) | (_12707.w << 24u)), as_type<float>(((_12754.x | (_12754.y << 8u)) | (_12754.z << 16u)) | (_12754.w << 24u))) * _1431.x) + (float2(as_type<float>(((_12811.x | (_12811.y << 8u)) | (_12811.z << 16u)) | (_12811.w << 24u)), as_type<float>(((_12858.x | (_12858.y << 8u)) | (_12858.z << 16u)) | (_12858.w << 24u))) * _1431.y)) + float2(as_type<float>(((_12915.x | (_12915.y << 8u)) | (_12915.z << 16u)) | (_12915.w << 24u)), as_type<float>(((_12962.x | (_12962.y << 8u)) | (_12962.z << 16u)) | (_12962.w << 24u)));
                            int _12478 = _18069 + 1;
                            int2 _12988 = int2(_77.get_width(), _77.get_height());
                            int _12989 = _12988.x;
                            uint4 _13003 = uint4((_77.read(uint2(int2(spvSMod(_12478, _12989), _12478 / _12989)), 0) * 255.0) + float4(0.5));
                            if (int(((_13003.x | (_13003.y << 8u)) | (_13003.z << 16u)) | (_13003.w << 24u)) == 1)
                            {
                                int _12484 = _18069 + 9;
                                int2 _13029 = int2(_77.get_width(), _77.get_height());
                                int _13030 = _13029.x;
                                uint4 _13044 = uint4((_77.read(uint2(int2(spvSMod(_12484, _13030), _12484 / _13030)), 0) * 255.0) + float4(0.5));
                                int _12486 = int(((_13044.x | (_13044.y << 8u)) | (_13044.z << 16u)) | (_13044.w << 24u));
                                int _12488 = _18069 + 10;
                                int _18076;
                                _18076 = 0;
                                int _18477;
                                for (int _18074 = _12488; _18074 < (_12488 + (_12486 * 4)); _18076 = _18477, _18074 += 4)
                                {
                                    int2 _13100 = int2(_77.get_width(), _77.get_height());
                                    int _13101 = _13100.x;
                                    uint4 _13115 = uint4((_77.read(uint2(int2(spvSMod(_18074, _13101), _18074 / _13101)), 0) * 255.0) + float4(0.5));
                                    float _13074 = as_type<float>(((_13115.x | (_13115.y << 8u)) | (_13115.z << 16u)) | (_13115.w << 24u));
                                    int _13066 = _18074 + 1;
                                    int2 _13147 = int2(_77.get_width(), _77.get_height());
                                    int _13148 = _13147.x;
                                    uint4 _13162 = uint4((_77.read(uint2(int2(spvSMod(_13066, _13148), _13066 / _13148)), 0) * 255.0) + float4(0.5));
                                    float _13121 = as_type<float>(((_13162.x | (_13162.y << 8u)) | (_13162.z << 16u)) | (_13162.w << 24u));
                                    int _13052 = _18074 + 2;
                                    int2 _13204 = int2(_77.get_width(), _77.get_height());
                                    int _13205 = _13204.x;
                                    uint4 _13219 = uint4((_77.read(uint2(int2(spvSMod(_13052, _13205), _13052 / _13205)), 0) * 255.0) + float4(0.5));
                                    int _13170 = _18074 + 3;
                                    int2 _13251 = int2(_77.get_width(), _77.get_height());
                                    int _13252 = _13251.x;
                                    uint4 _13266 = uint4((_77.read(uint2(int2(spvSMod(_13170, _13252), _13170 / _13252)), 0) * 255.0) + float4(0.5));
                                    float _13225 = as_type<float>(((_13266.x | (_13266.y << 8u)) | (_13266.z << 16u)) | (_13266.w << 24u));
                                    bool _12511 = (_13121 <= _12650.y) != (_13225 <= _12650.y);
                                    bool _12537;
                                    if (_12511)
                                    {
                                        _12537 = (_13074 + (((_12650.y - _13121) * (as_type<float>(((_13219.x | (_13219.y << 8u)) | (_13219.z << 16u)) | (_13219.w << 24u)) - _13074)) / (_13225 - _13121))) > _12650.x;
                                    }
                                    else
                                    {
                                        _12537 = _12511;
                                    }
                                    if (_12537)
                                    {
                                        _18477 = _18076 + ((_13225 > _13121) ? 1 : (-1));
                                    }
                                    else
                                    {
                                        _18477 = _18076;
                                    }
                                }
                                int _12553 = _18069 + 8;
                                int2 _13292 = int2(_77.get_width(), _77.get_height());
                                int _13293 = _13292.x;
                                uint4 _13307 = uint4((_77.read(uint2(int2(spvSMod(_12553, _13293), _12553 / _13293)), 0) * 255.0) + float4(0.5));
                                bool _18077;
                                if ((((_13307.x | (_13307.y << 8u)) | (_13307.z << 16u)) | (_13307.w << 24u)) == 0u)
                                {
                                    _18077 = _18076 == 0;
                                }
                                else
                                {
                                    _18077 = (_18076 & 1) == 0;
                                }
                                if (_18077)
                                {
                                    _18096 = false;
                                    _18085 = true;
                                    break;
                                }
                            }
                            else
                            {
                                int _12569 = _18069 + 8;
                                int2 _13363 = int2(_77.get_width(), _77.get_height());
                                int _13364 = _13363.x;
                                uint4 _13378 = uint4((_77.read(uint2(int2(spvSMod(_12569, _13364), _12569 / _13364)), 0) * 255.0) + float4(0.5));
                                int _13329 = _18069 + 9;
                                int2 _13410 = int2(_77.get_width(), _77.get_height());
                                int _13411 = _13410.x;
                                uint4 _13425 = uint4((_77.read(uint2(int2(spvSMod(_13329, _13411), _13329 / _13411)), 0) * 255.0) + float4(0.5));
                                int _13315 = _18069 + 10;
                                int2 _13467 = int2(_77.get_width(), _77.get_height());
                                int _13468 = _13467.x;
                                uint4 _13482 = uint4((_77.read(uint2(int2(spvSMod(_13315, _13468), _13315 / _13468)), 0) * 255.0) + float4(0.5));
                                int _13433 = _18069 + 11;
                                int2 _13514 = int2(_77.get_width(), _77.get_height());
                                int _13515 = _13514.x;
                                uint4 _13529 = uint4((_77.read(uint2(int2(spvSMod(_13433, _13515), _13433 / _13515)), 0) * 255.0) + float4(0.5));
                                float4 _13321 = float4(as_type<float>(((_13378.x | (_13378.y << 8u)) | (_13378.z << 16u)) | (_13378.w << 24u)), as_type<float>(((_13425.x | (_13425.y << 8u)) | (_13425.z << 16u)) | (_13425.w << 24u)), as_type<float>(((_13482.x | (_13482.y << 8u)) | (_13482.z << 16u)) | (_13482.w << 24u)), as_type<float>(((_13529.x | (_13529.y << 8u)) | (_13529.z << 16u)) | (_13529.w << 24u)));
                                int _12572 = _18069 + 12;
                                int2 _13585 = int2(_77.get_width(), _77.get_height());
                                int _13586 = _13585.x;
                                uint4 _13600 = uint4((_77.read(uint2(int2(spvSMod(_12572, _13586), _12572 / _13586)), 0) * 255.0) + float4(0.5));
                                int _13551 = _18069 + 13;
                                int2 _13632 = int2(_77.get_width(), _77.get_height());
                                int _13633 = _13632.x;
                                uint4 _13647 = uint4((_77.read(uint2(int2(spvSMod(_13551, _13633), _13551 / _13633)), 0) * 255.0) + float4(0.5));
                                int _13537 = _18069 + 14;
                                int2 _13689 = int2(_77.get_width(), _77.get_height());
                                int _13690 = _13689.x;
                                uint4 _13704 = uint4((_77.read(uint2(int2(spvSMod(_13537, _13690), _13537 / _13690)), 0) * 255.0) + float4(0.5));
                                int _13655 = _18069 + 15;
                                int2 _13736 = int2(_77.get_width(), _77.get_height());
                                int _13737 = _13736.x;
                                uint4 _13751 = uint4((_77.read(uint2(int2(spvSMod(_13655, _13737), _13655 / _13737)), 0) * 255.0) + float4(0.5));
                                bool _18073;
                                do
                                {
                                    bool _13768 = any(_12650 < _13321.xy);
                                    bool _13777;
                                    if (!_13768)
                                    {
                                        _13777 = any(_12650 >= _13321.zw);
                                    }
                                    else
                                    {
                                        _13777 = _13768;
                                    }
                                    if (_13777)
                                    {
                                        _18073 = false;
                                        break;
                                    }
                                    float2 _13785 = (_13321.zw - _13321.xy) * 0.5;
                                    float2 _13791 = _12650 - (_13321.xy + _13785);
                                    float _18072;
                                    if (_13791.y < 0.0)
                                    {
                                        _18072 = (_13791.x < 0.0) ? as_type<float>(((_13600.x | (_13600.y << 8u)) | (_13600.z << 16u)) | (_13600.w << 24u)) : as_type<float>(((_13647.x | (_13647.y << 8u)) | (_13647.z << 16u)) | (_13647.w << 24u));
                                    }
                                    else
                                    {
                                        _18072 = (_13791.x < 0.0) ? as_type<float>(((_13751.x | (_13751.y << 8u)) | (_13751.z << 16u)) | (_13751.w << 24u)) : as_type<float>(((_13704.x | (_13704.y << 8u)) | (_13704.z << 16u)) | (_13704.w << 24u));
                                    }
                                    float2 _13829 = fast::max((abs(_13791) - _13785) + float2(_18072), float2(0.0));
                                    _18073 = dot(_13829, _13829) <= (_18072 * _18072);
                                    break;
                                } while(false);
                                if (!_18073)
                                {
                                    _18096 = false;
                                    _18085 = true;
                                    break;
                                }
                            }
                            int2 _13864 = int2(_77.get_width(), _77.get_height());
                            int _13865 = _13864.x;
                            uint4 _13879 = uint4((_77.read(uint2(int2(spvSMod(_18069, _13865), _18069 / _13865)), 0) * 255.0) + float4(0.5));
                            _18069 = int(((_13879.x | (_13879.y << 8u)) | (_13879.z << 16u)) | (_13879.w << 24u));
                            continue;
                        }
                        else
                        {
                            _18096 = _18098;
                            _18085 = false;
                            break;
                        }
                    }
                    if (_18085)
                    {
                        _18095 = _18096;
                        break;
                    }
                    _18095 = true;
                    break;
                } while(false);
                if (!_18095)
                {
                    _18124 = false;
                    break;
                }
                int _12286 = in.m_467 + 4;
                int2 _13942 = int2(_77.get_width(), _77.get_height());
                int _13943 = _13942.x;
                uint4 _13957 = uint4((_77.read(uint2(int2(spvSMod(_12286, _13943), _12286 / _13943)), 0) * 255.0) + float4(0.5));
                int _13908 = in.m_467 + 5;
                int2 _13989 = int2(_77.get_width(), _77.get_height());
                int _13990 = _13989.x;
                uint4 _14004 = uint4((_77.read(uint2(int2(spvSMod(_13908, _13990), _13908 / _13990)), 0) * 255.0) + float4(0.5));
                int _13891 = in.m_467 + 6;
                int2 _14046 = int2(_77.get_width(), _77.get_height());
                int _14047 = _14046.x;
                uint4 _14061 = uint4((_77.read(uint2(int2(spvSMod(_13891, _14047), _13891 / _14047)), 0) * 255.0) + float4(0.5));
                int _14012 = in.m_467 + 7;
                int2 _14093 = int2(_77.get_width(), _77.get_height());
                int _14094 = _14093.x;
                uint4 _14108 = uint4((_77.read(uint2(int2(spvSMod(_14012, _14094), _14012 / _14094)), 0) * 255.0) + float4(0.5));
                int _13898 = in.m_467 + 8;
                int2 _14150 = int2(_77.get_width(), _77.get_height());
                int _14151 = _14150.x;
                uint4 _14165 = uint4((_77.read(uint2(int2(spvSMod(_13898, _14151), _13898 / _14151)), 0) * 255.0) + float4(0.5));
                int _14116 = in.m_467 + 9;
                int2 _14197 = int2(_77.get_width(), _77.get_height());
                int _14198 = _14197.x;
                uint4 _14212 = uint4((_77.read(uint2(int2(spvSMod(_14116, _14198), _14116 / _14198)), 0) * 255.0) + float4(0.5));
                float2 _13900 = ((float2(as_type<float>(((_13957.x | (_13957.y << 8u)) | (_13957.z << 16u)) | (_13957.w << 24u)), as_type<float>(((_14004.x | (_14004.y << 8u)) | (_14004.z << 16u)) | (_14004.w << 24u))) * _1431.x) + (float2(as_type<float>(((_14061.x | (_14061.y << 8u)) | (_14061.z << 16u)) | (_14061.w << 24u)), as_type<float>(((_14108.x | (_14108.y << 8u)) | (_14108.z << 16u)) | (_14108.w << 24u))) * _1431.y)) + float2(as_type<float>(((_14165.x | (_14165.y << 8u)) | (_14165.z << 16u)) | (_14165.w << 24u)), as_type<float>(((_14212.x | (_14212.y << 8u)) | (_14212.z << 16u)) | (_14212.w << 24u)));
                int2 _14268 = int2(_77.get_width(), _77.get_height());
                int _14269 = _14268.x;
                uint4 _14283 = uint4((_77.read(uint2(int2(spvSMod(_1020, _14269), _1020 / _14269)), 0) * 255.0) + float4(0.5));
                int _14234 = in.m_467 + 11;
                int2 _14315 = int2(_77.get_width(), _77.get_height());
                int _14316 = _14315.x;
                uint4 _14330 = uint4((_77.read(uint2(int2(spvSMod(_14234, _14316), _14234 / _14316)), 0) * 255.0) + float4(0.5));
                int _14220 = in.m_467 + 12;
                int2 _14372 = int2(_77.get_width(), _77.get_height());
                int _14373 = _14372.x;
                uint4 _14387 = uint4((_77.read(uint2(int2(spvSMod(_14220, _14373), _14220 / _14373)), 0) * 255.0) + float4(0.5));
                int _14338 = in.m_467 + 13;
                int2 _14419 = int2(_77.get_width(), _77.get_height());
                int _14420 = _14419.x;
                uint4 _14434 = uint4((_77.read(uint2(int2(spvSMod(_14338, _14420), _14338 / _14420)), 0) * 255.0) + float4(0.5));
                float4 _14226 = float4(as_type<float>(((_14283.x | (_14283.y << 8u)) | (_14283.z << 16u)) | (_14283.w << 24u)), as_type<float>(((_14330.x | (_14330.y << 8u)) | (_14330.z << 16u)) | (_14330.w << 24u)), as_type<float>(((_14387.x | (_14387.y << 8u)) | (_14387.z << 16u)) | (_14387.w << 24u)), as_type<float>(((_14434.x | (_14434.y << 8u)) | (_14434.z << 16u)) | (_14434.w << 24u)));
                if (_925 == 3)
                {
                    int _12295 = in.m_467 + 16;
                    int _12297 = in.m_467 + 14;
                    int2 _14460 = int2(_77.get_width(), _77.get_height());
                    int _14461 = _14460.x;
                    uint4 _14475 = uint4((_77.read(uint2(int2(spvSMod(_12297, _14461), _12297 / _14461)), 0) * 255.0) + float4(0.5));
                    int _12301 = _12295 + (int(((_14475.x | (_14475.y << 8u)) | (_14475.z << 16u)) | (_14475.w << 24u)) * 4);
                    int _18119;
                    _18119 = 0;
                    int _18499;
                    for (int _18118 = _12295; _18118 < _12301; _18119 = _18499, _18118 += 4)
                    {
                        int2 _14531 = int2(_77.get_width(), _77.get_height());
                        int _14532 = _14531.x;
                        uint4 _14546 = uint4((_77.read(uint2(int2(spvSMod(_18118, _14532), _18118 / _14532)), 0) * 255.0) + float4(0.5));
                        float _14505 = as_type<float>(((_14546.x | (_14546.y << 8u)) | (_14546.z << 16u)) | (_14546.w << 24u));
                        int _14497 = _18118 + 1;
                        int2 _14578 = int2(_77.get_width(), _77.get_height());
                        int _14579 = _14578.x;
                        uint4 _14593 = uint4((_77.read(uint2(int2(spvSMod(_14497, _14579), _14497 / _14579)), 0) * 255.0) + float4(0.5));
                        float _14552 = as_type<float>(((_14593.x | (_14593.y << 8u)) | (_14593.z << 16u)) | (_14593.w << 24u));
                        int _14483 = _18118 + 2;
                        int2 _14635 = int2(_77.get_width(), _77.get_height());
                        int _14636 = _14635.x;
                        uint4 _14650 = uint4((_77.read(uint2(int2(spvSMod(_14483, _14636), _14483 / _14636)), 0) * 255.0) + float4(0.5));
                        int _14601 = _18118 + 3;
                        int2 _14682 = int2(_77.get_width(), _77.get_height());
                        int _14683 = _14682.x;
                        uint4 _14697 = uint4((_77.read(uint2(int2(spvSMod(_14601, _14683), _14601 / _14683)), 0) * 255.0) + float4(0.5));
                        float _14656 = as_type<float>(((_14697.x | (_14697.y << 8u)) | (_14697.z << 16u)) | (_14697.w << 24u));
                        bool _12322 = (_14552 <= _13900.y) != (_14656 <= _13900.y);
                        bool _12348;
                        if (_12322)
                        {
                            _12348 = (_14505 + (((_13900.y - _14552) * (as_type<float>(((_14650.x | (_14650.y << 8u)) | (_14650.z << 16u)) | (_14650.w << 24u)) - _14505)) / (_14656 - _14552))) > _13900.x;
                        }
                        else
                        {
                            _12348 = _12322;
                        }
                        if (_12348)
                        {
                            _18499 = _18119 + ((_14656 > _14552) ? 1 : (-1));
                        }
                        else
                        {
                            _18499 = _18119;
                        }
                    }
                    int _12364 = in.m_467 + 15;
                    int2 _14723 = int2(_77.get_width(), _77.get_height());
                    int _14724 = _14723.x;
                    uint4 _14738 = uint4((_77.read(uint2(int2(spvSMod(_12364, _14724), _12364 / _14724)), 0) * 255.0) + float4(0.5));
                    bool _18120;
                    if ((((_14738.x | (_14738.y << 8u)) | (_14738.z << 16u)) | (_14738.w << 24u)) == 0u)
                    {
                        _18120 = _18119 != 0;
                    }
                    else
                    {
                        _18120 = (_18119 & 1) != 0;
                    }
                    _18124 = _18120;
                    break;
                }
                if (_1255 || _927)
                {
                    bool _12393 = all(_13900 >= _14226.xy);
                    bool _12401;
                    if (_12393)
                    {
                        _12401 = all(_13900 < _14226.zw);
                    }
                    else
                    {
                        _12401 = _12393;
                    }
                    _18124 = _12401;
                    break;
                }
                int _12404 = in.m_467 + 14;
                int2 _14794 = int2(_77.get_width(), _77.get_height());
                int _14795 = _14794.x;
                uint4 _14809 = uint4((_77.read(uint2(int2(spvSMod(_12404, _14795), _12404 / _14795)), 0) * 255.0) + float4(0.5));
                float _14768 = as_type<float>(((_14809.x | (_14809.y << 8u)) | (_14809.z << 16u)) | (_14809.w << 24u));
                int _14760 = in.m_467 + 15;
                int2 _14841 = int2(_77.get_width(), _77.get_height());
                int _14842 = _14841.x;
                uint4 _14856 = uint4((_77.read(uint2(int2(spvSMod(_14760, _14842), _14760 / _14842)), 0) * 255.0) + float4(0.5));
                float _14815 = as_type<float>(((_14856.x | (_14856.y << 8u)) | (_14856.z << 16u)) | (_14856.w << 24u));
                int _14746 = in.m_467 + 16;
                int2 _14898 = int2(_77.get_width(), _77.get_height());
                int _14899 = _14898.x;
                uint4 _14913 = uint4((_77.read(uint2(int2(spvSMod(_14746, _14899), _14746 / _14899)), 0) * 255.0) + float4(0.5));
                float _14872 = as_type<float>(((_14913.x | (_14913.y << 8u)) | (_14913.z << 16u)) | (_14913.w << 24u));
                int _14864 = in.m_467 + 17;
                int2 _14945 = int2(_77.get_width(), _77.get_height());
                int _14946 = _14945.x;
                uint4 _14960 = uint4((_77.read(uint2(int2(spvSMod(_14864, _14946), _14864 / _14946)), 0) * 255.0) + float4(0.5));
                float _14919 = as_type<float>(((_14960.x | (_14960.y << 8u)) | (_14960.z << 16u)) | (_14960.w << 24u));
                bool _18113;
                do
                {
                    bool _14977 = any(_13900 < _14226.xy);
                    bool _14986;
                    if (!_14977)
                    {
                        _14986 = any(_13900 >= _14226.zw);
                    }
                    else
                    {
                        _14986 = _14977;
                    }
                    if (_14986)
                    {
                        _18113 = false;
                        break;
                    }
                    float2 _14994 = (_14226.zw - _14226.xy) * 0.5;
                    float2 _15000 = _13900 - (_14226.xy + _14994);
                    float _18112;
                    if (_15000.y < 0.0)
                    {
                        _18112 = (_15000.x < 0.0) ? _14768 : _14815;
                    }
                    else
                    {
                        _18112 = (_15000.x < 0.0) ? _14919 : _14872;
                    }
                    float2 _15038 = fast::max((abs(_15000) - _14994) + float2(_18112), float2(0.0));
                    _18113 = dot(_15038, _15038) <= (_18112 * _18112);
                    break;
                } while(false);
                if (!_18113)
                {
                    _18124 = false;
                    break;
                }
                if (_925 != 2)
                {
                    _18124 = true;
                    break;
                }
                int _12418 = in.m_467 + 18;
                int2 _15079 = int2(_77.get_width(), _77.get_height());
                int _15080 = _15079.x;
                uint4 _15094 = uint4((_77.read(uint2(int2(spvSMod(_12418, _15080), _12418 / _15080)), 0) * 255.0) + float4(0.5));
                float _15053 = as_type<float>(((_15094.x | (_15094.y << 8u)) | (_15094.z << 16u)) | (_15094.w << 24u));
                float _12423 = -_15053;
                float4 _12427 = _14226 + float4(_15053, _15053, _12423, _12423);
                float4 _12433 = fast::max(float4(_14768, _14815, _14872, _14919) - float4(_15053), float4(0.0));
                bool _18117;
                do
                {
                    float2 _15109 = _12427.xy;
                    bool _15111 = any(_13900 < _15109);
                    bool _15120;
                    if (!_15111)
                    {
                        _15120 = any(_13900 >= _12427.zw);
                    }
                    else
                    {
                        _15120 = _15111;
                    }
                    if (_15120)
                    {
                        _18117 = false;
                        break;
                    }
                    float2 _15128 = (_12427.zw - _15109) * 0.5;
                    float2 _15134 = _13900 - (_15109 + _15128);
                    float _18116;
                    if (_15134.y < 0.0)
                    {
                        float _18115;
                        if (_15134.x < 0.0)
                        {
                            _18115 = _12433.x;
                        }
                        else
                        {
                            _18115 = _12433.y;
                        }
                        _18116 = _18115;
                    }
                    else
                    {
                        float _18114;
                        if (_15134.x < 0.0)
                        {
                            _18114 = _12433.w;
                        }
                        else
                        {
                            _18114 = _12433.z;
                        }
                        _18116 = _18114;
                    }
                    float2 _15172 = fast::max((abs(_15134) - _15128) + float2(_18116), float2(0.0));
                    _18117 = dot(_15172, _15172) <= (_18116 * _18116);
                    break;
                } while(false);
                _18124 = !_18117;
                break;
            } while(false);
            if (_18124)
            {
                _18474 = _18044 + 0.25;
            }
            else
            {
                _18474 = _18044;
            }
        }
        if (_18044 == 0.0)
        {
            discard_fragment();
        }
        int _1451 = in.m_467 + 2;
        int2 _15207 = int2(_77.get_width(), _77.get_height());
        int _15208 = _15207.x;
        uint4 _15222 = uint4((_77.read(uint2(int2(spvSMod(_1451, _15208), _1451 / _15208)), 0) * 255.0) + float4(0.5));
        int _1454 = int(((_15222.x | (_15222.y << 8u)) | (_15222.z << 16u)) | (_15222.w << 24u));
        float4 _18056;
        do
        {
            int2 _15424 = int2(_77.get_width(), _77.get_height());
            int _15425 = _15424.x;
            uint4 _15439 = uint4((_77.read(uint2(int2(spvSMod(_1454, _15425), _1454 / _15425)), 0) * 255.0) + float4(0.5));
            int _15254 = int(((_15439.x | (_15439.y << 8u)) | (_15439.z << 16u)) | (_15439.w << 24u));
            if (_15254 == 0)
            {
                int _15259 = _1454 + 1;
                int2 _15453 = int2(_77.get_width(), _77.get_height());
                int _15454 = _15453.x;
                _18056 = float4(uint4((_77.read(uint2(int2(spvSMod(_15259, _15454), _15259 / _15454)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            int _15264 = _1454 + 1;
            int2 _15510 = int2(_77.get_width(), _77.get_height());
            int _15511 = _15510.x;
            uint4 _15525 = uint4((_77.read(uint2(int2(spvSMod(_15264, _15511), _15264 / _15511)), 0) * 255.0) + float4(0.5));
            int _15476 = _1454 + 2;
            int2 _15557 = int2(_77.get_width(), _77.get_height());
            int _15558 = _15557.x;
            uint4 _15572 = uint4((_77.read(uint2(int2(spvSMod(_15476, _15558), _15476 / _15558)), 0) * 255.0) + float4(0.5));
            float2 _15266 = in.m_296 - float2(as_type<float>(((_15525.x | (_15525.y << 8u)) | (_15525.z << 16u)) | (_15525.w << 24u)), as_type<float>(((_15572.x | (_15572.y << 8u)) | (_15572.z << 16u)) | (_15572.w << 24u)));
            int _15268 = _1454 + 3;
            int2 _15614 = int2(_77.get_width(), _77.get_height());
            int _15615 = _15614.x;
            uint4 _15629 = uint4((_77.read(uint2(int2(spvSMod(_15268, _15615), _15268 / _15615)), 0) * 255.0) + float4(0.5));
            float _15588 = as_type<float>(((_15629.x | (_15629.y << 8u)) | (_15629.z << 16u)) | (_15629.w << 24u));
            int _15580 = _1454 + 4;
            int2 _15661 = int2(_77.get_width(), _77.get_height());
            int _15662 = _15661.x;
            uint4 _15676 = uint4((_77.read(uint2(int2(spvSMod(_15580, _15662), _15580 / _15662)), 0) * 255.0) + float4(0.5));
            float _18045;
            if (_15254 == 1)
            {
                _18045 = dot(_15266, float2(_15588, as_type<float>(((_15676.x | (_15676.y << 8u)) | (_15676.z << 16u)) | (_15676.w << 24u))));
            }
            else
            {
                float _18046;
                if (_15254 == 2)
                {
                    _18046 = length(_15266) * _15588;
                }
                else
                {
                    _18046 = fract(((precise::atan2(_15266.y, _15266.x) * 0.15915493667125701904296875) + 0.5) - _15588);
                }
                _18045 = _18046;
            }
            int _15300 = _1454 + 5;
            int2 _15702 = int2(_77.get_width(), _77.get_height());
            int _15703 = _15702.x;
            uint4 _15717 = uint4((_77.read(uint2(int2(spvSMod(_15300, _15703), _15300 / _15703)), 0) * 255.0) + float4(0.5));
            int _15302 = int(((_15717.x | (_15717.y << 8u)) | (_15717.z << 16u)) | (_15717.w << 24u));
            float _18047;
            if (_15302 == 1)
            {
                _18047 = fract(_18045);
            }
            else
            {
                _18047 = _18045;
            }
            float _18048;
            if (_15302 == 2)
            {
                _18048 = 1.0 - abs(mod(_18047, 2.0) - 1.0);
            }
            else
            {
                _18048 = _18047;
            }
            int _15319 = _1454 + 6;
            int2 _15743 = int2(_77.get_width(), _77.get_height());
            int _15744 = _15743.x;
            uint4 _15758 = uint4((_77.read(uint2(int2(spvSMod(_15319, _15744), _15319 / _15744)), 0) * 255.0) + float4(0.5));
            int _15321 = int(((_15758.x | (_15758.y << 8u)) | (_15758.z << 16u)) | (_15758.w << 24u));
            int _15323 = _1454 + 7;
            if (_15321 == 0)
            {
                _18056 = float4(0.0);
                break;
            }
            if ((_15321 == 1) || (_18048 <= 0.0))
            {
                int _15335 = _1454 + 8;
                int2 _15772 = int2(_77.get_width(), _77.get_height());
                int _15773 = _15772.x;
                _18056 = float4(uint4((_77.read(uint2(int2(spvSMod(_15335, _15773), _15335 / _15773)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            if (_18048 >= 1.0)
            {
                int _15345 = (_15323 + (2 * _15321)) - 1;
                int2 _15801 = int2(_77.get_width(), _77.get_height());
                int _15802 = _15801.x;
                _18056 = float4(uint4((_77.read(uint2(int2(spvSMod(_15345, _15802), _15345 / _15802)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            int _18051;
            _18051 = _15323;
            int _18049 = 1;
            for (;;)
            {
                bool _15353 = _18049 < (_15321 - 1);
                bool _15361;
                if (_15353)
                {
                    int _15357 = _18051 + 2;
                    int2 _15848 = int2(_77.get_width(), _77.get_height());
                    int _15849 = _15848.x;
                    uint4 _15863 = uint4((_77.read(uint2(int2(spvSMod(_15357, _15849), _15357 / _15849)), 0) * 255.0) + float4(0.5));
                    _15361 = _18048 > as_type<float>(((_15863.x | (_15863.y << 8u)) | (_15863.z << 16u)) | (_15863.w << 24u));
                }
                else
                {
                    _15361 = _15353;
                }
                if (_15361)
                {
                    _18051 += 2;
                    _18049++;
                    continue;
                }
                else
                {
                    break;
                }
            }
            int2 _15895 = int2(_77.get_width(), _77.get_height());
            int _15896 = _15895.x;
            uint4 _15910 = uint4((_77.read(uint2(int2(spvSMod(_18051, _15896), _18051 / _15896)), 0) * 255.0) + float4(0.5));
            float _15869 = as_type<float>(((_15910.x | (_15910.y << 8u)) | (_15910.z << 16u)) | (_15910.w << 24u));
            int _15372 = _18051 + 2;
            int2 _15942 = int2(_77.get_width(), _77.get_height());
            int _15943 = _15942.x;
            uint4 _15957 = uint4((_77.read(uint2(int2(spvSMod(_15372, _15943), _15372 / _15943)), 0) * 255.0) + float4(0.5));
            float _15916 = as_type<float>(((_15957.x | (_15957.y << 8u)) | (_15957.z << 16u)) | (_15957.w << 24u));
            int _15375 = _18051 + 1;
            int2 _15971 = int2(_77.get_width(), _77.get_height());
            int _15972 = _15971.x;
            int _15378 = _18051 + 3;
            int2 _16000 = int2(_77.get_width(), _77.get_height());
            int _16001 = _16000.x;
            float _18054;
            if (_15916 > _15869)
            {
                _18054 = fast::clamp((_18048 - _15869) / (_15916 - _15869), 0.0, 1.0);
            }
            else
            {
                _18054 = 0.0;
            }
            _18056 = mix(float4(uint4((_77.read(uint2(int2(spvSMod(_15375, _15972), _15375 / _15972)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_77.read(uint2(int2(spvSMod(_15378, _16001), _15378 / _16001)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_18054));
            break;
        } while(false);
        float4 _18065;
        if (_1255)
        {
            int2 _16071 = int2(_77.get_width(), _77.get_height());
            int _16072 = _16071.x;
            uint4 _16086 = uint4((_77.read(uint2(int2(spvSMod(_1020, _16072), _1020 / _16072)), 0) * 255.0) + float4(0.5));
            int _16037 = in.m_467 + 11;
            int2 _16118 = int2(_77.get_width(), _77.get_height());
            int _16119 = _16118.x;
            uint4 _16133 = uint4((_77.read(uint2(int2(spvSMod(_16037, _16119), _16037 / _16119)), 0) * 255.0) + float4(0.5));
            int _16023 = in.m_467 + 12;
            int2 _16175 = int2(_77.get_width(), _77.get_height());
            int _16176 = _16175.x;
            uint4 _16190 = uint4((_77.read(uint2(int2(spvSMod(_16023, _16176), _16023 / _16176)), 0) * 255.0) + float4(0.5));
            int _16141 = in.m_467 + 13;
            int2 _16222 = int2(_77.get_width(), _77.get_height());
            int _16223 = _16222.x;
            uint4 _16237 = uint4((_77.read(uint2(int2(spvSMod(_16141, _16223), _16141 / _16223)), 0) * 255.0) + float4(0.5));
            float4 _16029 = float4(as_type<float>(((_16086.x | (_16086.y << 8u)) | (_16086.z << 16u)) | (_16086.w << 24u)), as_type<float>(((_16133.x | (_16133.y << 8u)) | (_16133.z << 16u)) | (_16133.w << 24u)), as_type<float>(((_16190.x | (_16190.y << 8u)) | (_16190.z << 16u)) | (_16190.w << 24u)), as_type<float>(((_16237.x | (_16237.y << 8u)) | (_16237.z << 16u)) | (_16237.w << 24u)));
            int _1473 = in.m_467 + 14;
            int2 _16293 = int2(_77.get_width(), _77.get_height());
            int _16294 = _16293.x;
            uint4 _16308 = uint4((_77.read(uint2(int2(spvSMod(_1473, _16294), _1473 / _16294)), 0) * 255.0) + float4(0.5));
            int _16259 = in.m_467 + 15;
            int2 _16340 = int2(_77.get_width(), _77.get_height());
            int _16341 = _16340.x;
            uint4 _16355 = uint4((_77.read(uint2(int2(spvSMod(_16259, _16341), _16259 / _16341)), 0) * 255.0) + float4(0.5));
            int _16245 = in.m_467 + 16;
            int2 _16397 = int2(_77.get_width(), _77.get_height());
            int _16398 = _16397.x;
            uint4 _16412 = uint4((_77.read(uint2(int2(spvSMod(_16245, _16398), _16245 / _16398)), 0) * 255.0) + float4(0.5));
            int _16363 = in.m_467 + 17;
            int2 _16444 = int2(_77.get_width(), _77.get_height());
            int _16445 = _16444.x;
            uint4 _16459 = uint4((_77.read(uint2(int2(spvSMod(_16363, _16445), _16363 / _16445)), 0) * 255.0) + float4(0.5));
            float4 _16251 = float4(as_type<float>(((_16308.x | (_16308.y << 8u)) | (_16308.z << 16u)) | (_16308.w << 24u)), as_type<float>(((_16355.x | (_16355.y << 8u)) | (_16355.z << 16u)) | (_16355.w << 24u)), as_type<float>(((_16412.x | (_16412.y << 8u)) | (_16412.z << 16u)) | (_16412.w << 24u)), as_type<float>(((_16459.x | (_16459.y << 8u)) | (_16459.z << 16u)) | (_16459.w << 24u)));
            int _1478 = in.m_467 + 4;
            int2 _16522 = int2(_77.get_width(), _77.get_height());
            int _16523 = _16522.x;
            uint4 _16537 = uint4((_77.read(uint2(int2(spvSMod(_1478, _16523), _1478 / _16523)), 0) * 255.0) + float4(0.5));
            int _16488 = in.m_467 + 5;
            int2 _16569 = int2(_77.get_width(), _77.get_height());
            int _16570 = _16569.x;
            uint4 _16584 = uint4((_77.read(uint2(int2(spvSMod(_16488, _16570), _16488 / _16570)), 0) * 255.0) + float4(0.5));
            int _16471 = in.m_467 + 6;
            int2 _16626 = int2(_77.get_width(), _77.get_height());
            int _16627 = _16626.x;
            uint4 _16641 = uint4((_77.read(uint2(int2(spvSMod(_16471, _16627), _16471 / _16627)), 0) * 255.0) + float4(0.5));
            int _16592 = in.m_467 + 7;
            int2 _16673 = int2(_77.get_width(), _77.get_height());
            int _16674 = _16673.x;
            uint4 _16688 = uint4((_77.read(uint2(int2(spvSMod(_16592, _16674), _16592 / _16674)), 0) * 255.0) + float4(0.5));
            int _16478 = in.m_467 + 8;
            int2 _16730 = int2(_77.get_width(), _77.get_height());
            int _16731 = _16730.x;
            uint4 _16745 = uint4((_77.read(uint2(int2(spvSMod(_16478, _16731), _16478 / _16731)), 0) * 255.0) + float4(0.5));
            int _16696 = in.m_467 + 9;
            int2 _16777 = int2(_77.get_width(), _77.get_height());
            int _16778 = _16777.x;
            uint4 _16792 = uint4((_77.read(uint2(int2(spvSMod(_16696, _16778), _16696 / _16778)), 0) * 255.0) + float4(0.5));
            float2 _1485 = (((float2(as_type<float>(((_16537.x | (_16537.y << 8u)) | (_16537.z << 16u)) | (_16537.w << 24u)), as_type<float>(((_16584.x | (_16584.y << 8u)) | (_16584.z << 16u)) | (_16584.w << 24u))) * in.m_296.x) + (float2(as_type<float>(((_16641.x | (_16641.y << 8u)) | (_16641.z << 16u)) | (_16641.w << 24u)), as_type<float>(((_16688.x | (_16688.y << 8u)) | (_16688.z << 16u)) | (_16688.w << 24u))) * in.m_296.y)) + float2(as_type<float>(((_16745.x | (_16745.y << 8u)) | (_16745.z << 16u)) | (_16745.w << 24u)), as_type<float>(((_16792.x | (_16792.y << 8u)) | (_16792.z << 16u)) | (_16792.w << 24u)))) - _16029.xy;
            float4 _1500 = _1339.sample(_1339Smplr, mix(_16251.xy, _16251.zw, _1485 / (_16029.zw - _16029.xy)));
            float4 _18066;
            if (_1249)
            {
                _18066 = _18056 * _1500;
            }
            else
            {
                if (!_1251)
                {
                    int _1522 = in.m_467 + 3;
                    int2 _16824 = int2(_77.get_width(), _77.get_height());
                    int _16825 = _16824.x;
                    uint4 _16839 = uint4((_77.read(uint2(int2(spvSMod(_1522, _16825), _1522 / _16825)), 0) * 255.0) + float4(0.5));
                    float _1526 = as_type<float>(((_16839.x | (_16839.y << 8u)) | (_16839.z << 16u)) | (_16839.w << 24u)) * _18044;
                    out.m_1014 = float4((_18056.xyz * _1500.xyz) * _1526, (_18056.w * _1500.w) * _1526);
                    break;
                }
                float4 _18031 = _18056;
                _18031.w = _18056.w * _1500.w;
                _18066 = _18031;
            }
            _18065 = _18066;
        }
        else
        {
            _18065 = _18056;
        }
        int _1551 = in.m_467 + 3;
        int2 _16871 = int2(_77.get_width(), _77.get_height());
        int _16872 = _16871.x;
        uint4 _16886 = uint4((_77.read(uint2(int2(spvSMod(_1551, _16872), _1551 / _16872)), 0) * 255.0) + float4(0.5));
        out.m_1014 = float4(_18065.xyz, (_18065.w * as_type<float>(((_16886.x | (_16886.y << 8u)) | (_16886.z << 16u)) | (_16886.w << 24u))) * _18044);
        break;
    } while(false);
    return out;
}

