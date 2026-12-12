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

constant bool _6273 = {};

struct main0_out
{
    float4 m_771 [[color(0)]];
};

struct main0_in
{
    float2 m_282 [[user(locn0)]];
    int m_453 [[user(locn1)]];
};

fragment main0_out main0(main0_in in [[stage_in]], texture2d<float> _63 [[texture(0)]], texture2d<float> _860 [[texture(1)]], sampler _63Smplr [[sampler(0)]], sampler _860Smplr [[sampler(1)]])
{
    main0_out out = {};
    do
    {
        int2 _944 = int2(_63.get_width(), _63.get_height());
        int _945 = _944.x;
        uint4 _959 = uint4((_63.read(uint2(int2(spvSMod(in.m_453, _945), in.m_453 / _945)), 0) * 255.0) + float4(0.5));
        int _681 = int(((_959.x | (_959.y << 8u)) | (_959.z << 16u)) | (_959.w << 24u));
        bool _683 = _681 == 0;
        bool _692;
        if (_683)
        {
            int _687 = in.m_453 + 1;
            int2 _985 = int2(_63.get_width(), _63.get_height());
            int _986 = _985.x;
            uint4 _1000 = uint4((_63.read(uint2(int2(spvSMod(_687, _986), _687 / _986)), 0) * 255.0) + float4(0.5));
            _692 = int(((_1000.x | (_1000.y << 8u)) | (_1000.z << 16u)) | (_1000.w << 24u)) == 0;
        }
        else
        {
            _692 = _683;
        }
        if (_692)
        {
            int _697 = in.m_453 + 2;
            int2 _1026 = int2(_63.get_width(), _63.get_height());
            int _1027 = _1026.x;
            uint4 _1041 = uint4((_63.read(uint2(int2(spvSMod(_697, _1027), _697 / _1027)), 0) * 255.0) + float4(0.5));
            int _700 = int(((_1041.x | (_1041.y << 8u)) | (_1041.z << 16u)) | (_1041.w << 24u));
            int2 _1067 = int2(_63.get_width(), _63.get_height());
            int _1068 = _1067.x;
            uint4 _1082 = uint4((_63.read(uint2(int2(spvSMod(_700, _1068), _700 / _1068)), 0) * 255.0) + float4(0.5));
            if (int(((_1082.x | (_1082.y << 8u)) | (_1082.z << 16u)) | (_1082.w << 24u)) == 0)
            {
                int _711 = in.m_453 + 10;
                int2 _1138 = int2(_63.get_width(), _63.get_height());
                int _1139 = _1138.x;
                uint4 _1153 = uint4((_63.read(uint2(int2(spvSMod(_711, _1139), _711 / _1139)), 0) * 255.0) + float4(0.5));
                int _1104 = in.m_453 + 11;
                int2 _1185 = int2(_63.get_width(), _63.get_height());
                int _1186 = _1185.x;
                uint4 _1200 = uint4((_63.read(uint2(int2(spvSMod(_1104, _1186), _1104 / _1186)), 0) * 255.0) + float4(0.5));
                int _1090 = in.m_453 + 12;
                int2 _1242 = int2(_63.get_width(), _63.get_height());
                int _1243 = _1242.x;
                uint4 _1257 = uint4((_63.read(uint2(int2(spvSMod(_1090, _1243), _1090 / _1243)), 0) * 255.0) + float4(0.5));
                int _1208 = in.m_453 + 13;
                int2 _1289 = int2(_63.get_width(), _63.get_height());
                int _1290 = _1289.x;
                uint4 _1304 = uint4((_63.read(uint2(int2(spvSMod(_1208, _1290), _1208 / _1290)), 0) * 255.0) + float4(0.5));
                float4 _1096 = float4(as_type<float>(((_1153.x | (_1153.y << 8u)) | (_1153.z << 16u)) | (_1153.w << 24u)), as_type<float>(((_1200.x | (_1200.y << 8u)) | (_1200.z << 16u)) | (_1200.w << 24u)), as_type<float>(((_1257.x | (_1257.y << 8u)) | (_1257.z << 16u)) | (_1257.w << 24u)), as_type<float>(((_1304.x | (_1304.y << 8u)) | (_1304.z << 16u)) | (_1304.w << 24u)));
                int _716 = in.m_453 + 4;
                int2 _1367 = int2(_63.get_width(), _63.get_height());
                int _1368 = _1367.x;
                uint4 _1382 = uint4((_63.read(uint2(int2(spvSMod(_716, _1368), _716 / _1368)), 0) * 255.0) + float4(0.5));
                int _1333 = in.m_453 + 5;
                int2 _1414 = int2(_63.get_width(), _63.get_height());
                int _1415 = _1414.x;
                uint4 _1429 = uint4((_63.read(uint2(int2(spvSMod(_1333, _1415), _1333 / _1415)), 0) * 255.0) + float4(0.5));
                int _1316 = in.m_453 + 6;
                int2 _1471 = int2(_63.get_width(), _63.get_height());
                int _1472 = _1471.x;
                uint4 _1486 = uint4((_63.read(uint2(int2(spvSMod(_1316, _1472), _1316 / _1472)), 0) * 255.0) + float4(0.5));
                int _1437 = in.m_453 + 7;
                int2 _1518 = int2(_63.get_width(), _63.get_height());
                int _1519 = _1518.x;
                uint4 _1533 = uint4((_63.read(uint2(int2(spvSMod(_1437, _1519), _1437 / _1519)), 0) * 255.0) + float4(0.5));
                int _1323 = in.m_453 + 8;
                int2 _1575 = int2(_63.get_width(), _63.get_height());
                int _1576 = _1575.x;
                uint4 _1590 = uint4((_63.read(uint2(int2(spvSMod(_1323, _1576), _1323 / _1576)), 0) * 255.0) + float4(0.5));
                int _1541 = in.m_453 + 9;
                int2 _1622 = int2(_63.get_width(), _63.get_height());
                int _1623 = _1622.x;
                uint4 _1637 = uint4((_63.read(uint2(int2(spvSMod(_1541, _1623), _1541 / _1623)), 0) * 255.0) + float4(0.5));
                float2 _1325 = ((float2(as_type<float>(((_1382.x | (_1382.y << 8u)) | (_1382.z << 16u)) | (_1382.w << 24u)), as_type<float>(((_1429.x | (_1429.y << 8u)) | (_1429.z << 16u)) | (_1429.w << 24u))) * in.m_282.x) + (float2(as_type<float>(((_1486.x | (_1486.y << 8u)) | (_1486.z << 16u)) | (_1486.w << 24u)), as_type<float>(((_1533.x | (_1533.y << 8u)) | (_1533.z << 16u)) | (_1533.w << 24u))) * in.m_282.y)) + float2(as_type<float>(((_1590.x | (_1590.y << 8u)) | (_1590.z << 16u)) | (_1590.w << 24u)), as_type<float>(((_1637.x | (_1637.y << 8u)) | (_1637.z << 16u)) | (_1637.w << 24u)));
                bool _725 = all(_1325 >= _1096.xy);
                bool _733;
                if (_725)
                {
                    _733 = all(_1325 < _1096.zw);
                }
                else
                {
                    _733 = _725;
                }
                if (_733)
                {
                    int _738 = _700 + 1;
                    int2 _1651 = int2(_63.get_width(), _63.get_height());
                    int _1652 = _1651.x;
                    float4 _1645 = float4(uint4((_63.read(uint2(int2(spvSMod(_738, _1652), _738 / _1652)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    float2 _755 = fast::clamp(fast::min(_1325 - _1096.xy, _1096.zw - _1325) + float2(0.5), float2(0.0), float2(1.0));
                    int _757 = in.m_453 + 3;
                    int2 _1698 = int2(_63.get_width(), _63.get_height());
                    int _1699 = _1698.x;
                    uint4 _1713 = uint4((_63.read(uint2(int2(spvSMod(_757, _1699), _757 / _1699)), 0) * 255.0) + float4(0.5));
                    _1645.w = _1645.w * ((as_type<float>(((_1713.x | (_1713.y << 8u)) | (_1713.z << 16u)) | (_1713.w << 24u)) * _755.x) * _755.y);
                    out.m_771 = _1645;
                    break;
                }
                discard_fragment();
            }
        }
        int _777 = in.m_453 + 10;
        float _6211;
        _6211 = 0.0;
        bool _6267;
        float _6326;
        bool _6270;
        for (int _6210 = 0; _6210 < 4; _6270 = _6267, _6211 = _6326, _6210++)
        {
            float2 _801 = in.m_282 + ((float2(float(_6210 & 1), float(_6210 >> 1)) * 0.5) - float2(0.25));
            do
            {
                int _1754 = in.m_453 + 1;
                int2 _1960 = int2(_63.get_width(), _63.get_height());
                int _1961 = _1960.x;
                uint4 _1975 = uint4((_63.read(uint2(int2(spvSMod(_1754, _1961), _1754 / _1961)), 0) * 255.0) + float4(0.5));
                int _1756 = int(((_1975.x | (_1975.y << 8u)) | (_1975.z << 16u)) | (_1975.w << 24u));
                bool _6246;
                bool _6268;
                int _6236 = _1756;
                for (;;)
                {
                    if (_6236 != 0)
                    {
                        int _1763 = _6236 + 1;
                        int2 _2038 = int2(_63.get_width(), _63.get_height());
                        int _2039 = _2038.x;
                        uint4 _2053 = uint4((_63.read(uint2(int2(spvSMod(_1763, _2039), _1763 / _2039)), 0) * 255.0) + float4(0.5));
                        int _2004 = _6236 + 2;
                        int2 _2085 = int2(_63.get_width(), _63.get_height());
                        int _2086 = _2085.x;
                        uint4 _2100 = uint4((_63.read(uint2(int2(spvSMod(_2004, _2086), _2004 / _2086)), 0) * 255.0) + float4(0.5));
                        int _1987 = _6236 + 3;
                        int2 _2142 = int2(_63.get_width(), _63.get_height());
                        int _2143 = _2142.x;
                        uint4 _2157 = uint4((_63.read(uint2(int2(spvSMod(_1987, _2143), _1987 / _2143)), 0) * 255.0) + float4(0.5));
                        int _2108 = _6236 + 4;
                        int2 _2189 = int2(_63.get_width(), _63.get_height());
                        int _2190 = _2189.x;
                        uint4 _2204 = uint4((_63.read(uint2(int2(spvSMod(_2108, _2190), _2108 / _2190)), 0) * 255.0) + float4(0.5));
                        int _1994 = _6236 + 5;
                        int2 _2246 = int2(_63.get_width(), _63.get_height());
                        int _2247 = _2246.x;
                        uint4 _2261 = uint4((_63.read(uint2(int2(spvSMod(_1994, _2247), _1994 / _2247)), 0) * 255.0) + float4(0.5));
                        int _2212 = _6236 + 6;
                        int2 _2293 = int2(_63.get_width(), _63.get_height());
                        int _2294 = _2293.x;
                        uint4 _2308 = uint4((_63.read(uint2(int2(spvSMod(_2212, _2294), _2212 / _2294)), 0) * 255.0) + float4(0.5));
                        float2 _1996 = ((float2(as_type<float>(((_2053.x | (_2053.y << 8u)) | (_2053.z << 16u)) | (_2053.w << 24u)), as_type<float>(((_2100.x | (_2100.y << 8u)) | (_2100.z << 16u)) | (_2100.w << 24u))) * _801.x) + (float2(as_type<float>(((_2157.x | (_2157.y << 8u)) | (_2157.z << 16u)) | (_2157.w << 24u)), as_type<float>(((_2204.x | (_2204.y << 8u)) | (_2204.z << 16u)) | (_2204.w << 24u))) * _801.y)) + float2(as_type<float>(((_2261.x | (_2261.y << 8u)) | (_2261.z << 16u)) | (_2261.w << 24u)), as_type<float>(((_2308.x | (_2308.y << 8u)) | (_2308.z << 16u)) | (_2308.w << 24u)));
                        int _1767 = _6236 + 7;
                        int2 _2364 = int2(_63.get_width(), _63.get_height());
                        int _2365 = _2364.x;
                        uint4 _2379 = uint4((_63.read(uint2(int2(spvSMod(_1767, _2365), _1767 / _2365)), 0) * 255.0) + float4(0.5));
                        int _2330 = _6236 + 8;
                        int2 _2411 = int2(_63.get_width(), _63.get_height());
                        int _2412 = _2411.x;
                        uint4 _2426 = uint4((_63.read(uint2(int2(spvSMod(_2330, _2412), _2330 / _2412)), 0) * 255.0) + float4(0.5));
                        int _2316 = _6236 + 9;
                        int2 _2468 = int2(_63.get_width(), _63.get_height());
                        int _2469 = _2468.x;
                        uint4 _2483 = uint4((_63.read(uint2(int2(spvSMod(_2316, _2469), _2316 / _2469)), 0) * 255.0) + float4(0.5));
                        int _2434 = _6236 + 10;
                        int2 _2515 = int2(_63.get_width(), _63.get_height());
                        int _2516 = _2515.x;
                        uint4 _2530 = uint4((_63.read(uint2(int2(spvSMod(_2434, _2516), _2434 / _2516)), 0) * 255.0) + float4(0.5));
                        float4 _2322 = float4(as_type<float>(((_2379.x | (_2379.y << 8u)) | (_2379.z << 16u)) | (_2379.w << 24u)), as_type<float>(((_2426.x | (_2426.y << 8u)) | (_2426.z << 16u)) | (_2426.w << 24u)), as_type<float>(((_2483.x | (_2483.y << 8u)) | (_2483.z << 16u)) | (_2483.w << 24u)), as_type<float>(((_2530.x | (_2530.y << 8u)) | (_2530.z << 16u)) | (_2530.w << 24u)));
                        int _1770 = _6236 + 11;
                        int2 _2586 = int2(_63.get_width(), _63.get_height());
                        int _2587 = _2586.x;
                        uint4 _2601 = uint4((_63.read(uint2(int2(spvSMod(_1770, _2587), _1770 / _2587)), 0) * 255.0) + float4(0.5));
                        int _2552 = _6236 + 12;
                        int2 _2633 = int2(_63.get_width(), _63.get_height());
                        int _2634 = _2633.x;
                        uint4 _2648 = uint4((_63.read(uint2(int2(spvSMod(_2552, _2634), _2552 / _2634)), 0) * 255.0) + float4(0.5));
                        int _2538 = _6236 + 13;
                        int2 _2690 = int2(_63.get_width(), _63.get_height());
                        int _2691 = _2690.x;
                        uint4 _2705 = uint4((_63.read(uint2(int2(spvSMod(_2538, _2691), _2538 / _2691)), 0) * 255.0) + float4(0.5));
                        int _2656 = _6236 + 14;
                        int2 _2737 = int2(_63.get_width(), _63.get_height());
                        int _2738 = _2737.x;
                        uint4 _2752 = uint4((_63.read(uint2(int2(spvSMod(_2656, _2738), _2656 / _2738)), 0) * 255.0) + float4(0.5));
                        bool _6240;
                        do
                        {
                            bool _2769 = any(_1996 < _2322.xy);
                            bool _2778;
                            if (!_2769)
                            {
                                _2778 = any(_1996 >= _2322.zw);
                            }
                            else
                            {
                                _2778 = _2769;
                            }
                            if (_2778)
                            {
                                _6240 = false;
                                break;
                            }
                            float2 _2786 = (_2322.zw - _2322.xy) * 0.5;
                            float2 _2792 = _1996 - (_2322.xy + _2786);
                            float _6239;
                            if (_2792.y < 0.0)
                            {
                                _6239 = (_2792.x < 0.0) ? as_type<float>(((_2601.x | (_2601.y << 8u)) | (_2601.z << 16u)) | (_2601.w << 24u)) : as_type<float>(((_2648.x | (_2648.y << 8u)) | (_2648.z << 16u)) | (_2648.w << 24u));
                            }
                            else
                            {
                                _6239 = (_2792.x < 0.0) ? as_type<float>(((_2752.x | (_2752.y << 8u)) | (_2752.z << 16u)) | (_2752.w << 24u)) : as_type<float>(((_2705.x | (_2705.y << 8u)) | (_2705.z << 16u)) | (_2705.w << 24u));
                            }
                            float2 _2830 = fast::max((abs(_2792) - _2786) + float2(_6239), float2(0.0));
                            _6240 = dot(_2830, _2830) <= (_6239 * _6239);
                            break;
                        } while(false);
                        if (!_6240)
                        {
                            _6268 = false;
                            _6246 = true;
                            break;
                        }
                        int2 _2865 = int2(_63.get_width(), _63.get_height());
                        int _2866 = _2865.x;
                        uint4 _2880 = uint4((_63.read(uint2(int2(spvSMod(_6236, _2866), _6236 / _2866)), 0) * 255.0) + float4(0.5));
                        _6236 = int(((_2880.x | (_2880.y << 8u)) | (_2880.z << 16u)) | (_2880.w << 24u));
                        continue;
                    }
                    else
                    {
                        _6268 = _6270;
                        _6246 = false;
                        break;
                    }
                }
                if (_6246)
                {
                    _6267 = _6268;
                    break;
                }
                int _1785 = in.m_453 + 4;
                int2 _2943 = int2(_63.get_width(), _63.get_height());
                int _2944 = _2943.x;
                uint4 _2958 = uint4((_63.read(uint2(int2(spvSMod(_1785, _2944), _1785 / _2944)), 0) * 255.0) + float4(0.5));
                int _2909 = in.m_453 + 5;
                int2 _2990 = int2(_63.get_width(), _63.get_height());
                int _2991 = _2990.x;
                uint4 _3005 = uint4((_63.read(uint2(int2(spvSMod(_2909, _2991), _2909 / _2991)), 0) * 255.0) + float4(0.5));
                int _2892 = in.m_453 + 6;
                int2 _3047 = int2(_63.get_width(), _63.get_height());
                int _3048 = _3047.x;
                uint4 _3062 = uint4((_63.read(uint2(int2(spvSMod(_2892, _3048), _2892 / _3048)), 0) * 255.0) + float4(0.5));
                int _3013 = in.m_453 + 7;
                int2 _3094 = int2(_63.get_width(), _63.get_height());
                int _3095 = _3094.x;
                uint4 _3109 = uint4((_63.read(uint2(int2(spvSMod(_3013, _3095), _3013 / _3095)), 0) * 255.0) + float4(0.5));
                int _2899 = in.m_453 + 8;
                int2 _3151 = int2(_63.get_width(), _63.get_height());
                int _3152 = _3151.x;
                uint4 _3166 = uint4((_63.read(uint2(int2(spvSMod(_2899, _3152), _2899 / _3152)), 0) * 255.0) + float4(0.5));
                int _3117 = in.m_453 + 9;
                int2 _3198 = int2(_63.get_width(), _63.get_height());
                int _3199 = _3198.x;
                uint4 _3213 = uint4((_63.read(uint2(int2(spvSMod(_3117, _3199), _3117 / _3199)), 0) * 255.0) + float4(0.5));
                float2 _2901 = ((float2(as_type<float>(((_2958.x | (_2958.y << 8u)) | (_2958.z << 16u)) | (_2958.w << 24u)), as_type<float>(((_3005.x | (_3005.y << 8u)) | (_3005.z << 16u)) | (_3005.w << 24u))) * _801.x) + (float2(as_type<float>(((_3062.x | (_3062.y << 8u)) | (_3062.z << 16u)) | (_3062.w << 24u)), as_type<float>(((_3109.x | (_3109.y << 8u)) | (_3109.z << 16u)) | (_3109.w << 24u))) * _801.y)) + float2(as_type<float>(((_3166.x | (_3166.y << 8u)) | (_3166.z << 16u)) | (_3166.w << 24u)), as_type<float>(((_3213.x | (_3213.y << 8u)) | (_3213.z << 16u)) | (_3213.w << 24u)));
                int2 _3269 = int2(_63.get_width(), _63.get_height());
                int _3270 = _3269.x;
                uint4 _3284 = uint4((_63.read(uint2(int2(spvSMod(_777, _3270), _777 / _3270)), 0) * 255.0) + float4(0.5));
                int _3235 = in.m_453 + 11;
                int2 _3316 = int2(_63.get_width(), _63.get_height());
                int _3317 = _3316.x;
                uint4 _3331 = uint4((_63.read(uint2(int2(spvSMod(_3235, _3317), _3235 / _3317)), 0) * 255.0) + float4(0.5));
                int _3221 = in.m_453 + 12;
                int2 _3373 = int2(_63.get_width(), _63.get_height());
                int _3374 = _3373.x;
                uint4 _3388 = uint4((_63.read(uint2(int2(spvSMod(_3221, _3374), _3221 / _3374)), 0) * 255.0) + float4(0.5));
                int _3339 = in.m_453 + 13;
                int2 _3420 = int2(_63.get_width(), _63.get_height());
                int _3421 = _3420.x;
                uint4 _3435 = uint4((_63.read(uint2(int2(spvSMod(_3339, _3421), _3339 / _3421)), 0) * 255.0) + float4(0.5));
                float4 _3227 = float4(as_type<float>(((_3284.x | (_3284.y << 8u)) | (_3284.z << 16u)) | (_3284.w << 24u)), as_type<float>(((_3331.x | (_3331.y << 8u)) | (_3331.z << 16u)) | (_3331.w << 24u)), as_type<float>(((_3388.x | (_3388.y << 8u)) | (_3388.z << 16u)) | (_3388.w << 24u)), as_type<float>(((_3435.x | (_3435.y << 8u)) | (_3435.z << 16u)) | (_3435.w << 24u)));
                if (_681 == 3)
                {
                    int _1794 = in.m_453 + 16;
                    int _1796 = in.m_453 + 14;
                    int2 _3461 = int2(_63.get_width(), _63.get_height());
                    int _3462 = _3461.x;
                    uint4 _3476 = uint4((_63.read(uint2(int2(spvSMod(_1796, _3462), _1796 / _3462)), 0) * 255.0) + float4(0.5));
                    int _1800 = _1794 + (int(((_3476.x | (_3476.y << 8u)) | (_3476.z << 16u)) | (_3476.w << 24u)) * 4);
                    int _6262;
                    _6262 = 0;
                    int _6327;
                    for (int _6261 = _1794; _6261 < _1800; _6262 = _6327, _6261 += 4)
                    {
                        int2 _3532 = int2(_63.get_width(), _63.get_height());
                        int _3533 = _3532.x;
                        uint4 _3547 = uint4((_63.read(uint2(int2(spvSMod(_6261, _3533), _6261 / _3533)), 0) * 255.0) + float4(0.5));
                        float _3506 = as_type<float>(((_3547.x | (_3547.y << 8u)) | (_3547.z << 16u)) | (_3547.w << 24u));
                        int _3498 = _6261 + 1;
                        int2 _3579 = int2(_63.get_width(), _63.get_height());
                        int _3580 = _3579.x;
                        uint4 _3594 = uint4((_63.read(uint2(int2(spvSMod(_3498, _3580), _3498 / _3580)), 0) * 255.0) + float4(0.5));
                        float _3553 = as_type<float>(((_3594.x | (_3594.y << 8u)) | (_3594.z << 16u)) | (_3594.w << 24u));
                        int _3484 = _6261 + 2;
                        int2 _3636 = int2(_63.get_width(), _63.get_height());
                        int _3637 = _3636.x;
                        uint4 _3651 = uint4((_63.read(uint2(int2(spvSMod(_3484, _3637), _3484 / _3637)), 0) * 255.0) + float4(0.5));
                        int _3602 = _6261 + 3;
                        int2 _3683 = int2(_63.get_width(), _63.get_height());
                        int _3684 = _3683.x;
                        uint4 _3698 = uint4((_63.read(uint2(int2(spvSMod(_3602, _3684), _3602 / _3684)), 0) * 255.0) + float4(0.5));
                        float _3657 = as_type<float>(((_3698.x | (_3698.y << 8u)) | (_3698.z << 16u)) | (_3698.w << 24u));
                        bool _1821 = (_3553 <= _2901.y) != (_3657 <= _2901.y);
                        bool _1847;
                        if (_1821)
                        {
                            _1847 = (_3506 + (((_2901.y - _3553) * (as_type<float>(((_3651.x | (_3651.y << 8u)) | (_3651.z << 16u)) | (_3651.w << 24u)) - _3506)) / (_3657 - _3553))) > _2901.x;
                        }
                        else
                        {
                            _1847 = _1821;
                        }
                        if (_1847)
                        {
                            _6327 = _6262 + ((_3657 > _3553) ? 1 : (-1));
                        }
                        else
                        {
                            _6327 = _6262;
                        }
                    }
                    int _1863 = in.m_453 + 15;
                    int2 _3724 = int2(_63.get_width(), _63.get_height());
                    int _3725 = _3724.x;
                    uint4 _3739 = uint4((_63.read(uint2(int2(spvSMod(_1863, _3725), _1863 / _3725)), 0) * 255.0) + float4(0.5));
                    bool _6263;
                    if ((((_3739.x | (_3739.y << 8u)) | (_3739.z << 16u)) | (_3739.w << 24u)) == 0u)
                    {
                        _6263 = _6262 != 0;
                    }
                    else
                    {
                        _6263 = (_6262 & 1) != 0;
                    }
                    _6267 = _6263;
                    break;
                }
                if (((_681 == 4) || (_681 == 5)) || _683)
                {
                    bool _1889 = all(_2901 >= _3227.xy);
                    bool _1897;
                    if (_1889)
                    {
                        _1897 = all(_2901 < _3227.zw);
                    }
                    else
                    {
                        _1897 = _1889;
                    }
                    _6267 = _1897;
                    break;
                }
                int _1900 = in.m_453 + 14;
                int2 _3795 = int2(_63.get_width(), _63.get_height());
                int _3796 = _3795.x;
                uint4 _3810 = uint4((_63.read(uint2(int2(spvSMod(_1900, _3796), _1900 / _3796)), 0) * 255.0) + float4(0.5));
                float _3769 = as_type<float>(((_3810.x | (_3810.y << 8u)) | (_3810.z << 16u)) | (_3810.w << 24u));
                int _3761 = in.m_453 + 15;
                int2 _3842 = int2(_63.get_width(), _63.get_height());
                int _3843 = _3842.x;
                uint4 _3857 = uint4((_63.read(uint2(int2(spvSMod(_3761, _3843), _3761 / _3843)), 0) * 255.0) + float4(0.5));
                float _3816 = as_type<float>(((_3857.x | (_3857.y << 8u)) | (_3857.z << 16u)) | (_3857.w << 24u));
                int _3747 = in.m_453 + 16;
                int2 _3899 = int2(_63.get_width(), _63.get_height());
                int _3900 = _3899.x;
                uint4 _3914 = uint4((_63.read(uint2(int2(spvSMod(_3747, _3900), _3747 / _3900)), 0) * 255.0) + float4(0.5));
                float _3873 = as_type<float>(((_3914.x | (_3914.y << 8u)) | (_3914.z << 16u)) | (_3914.w << 24u));
                int _3865 = in.m_453 + 17;
                int2 _3946 = int2(_63.get_width(), _63.get_height());
                int _3947 = _3946.x;
                uint4 _3961 = uint4((_63.read(uint2(int2(spvSMod(_3865, _3947), _3865 / _3947)), 0) * 255.0) + float4(0.5));
                float _3920 = as_type<float>(((_3961.x | (_3961.y << 8u)) | (_3961.z << 16u)) | (_3961.w << 24u));
                bool _6256;
                do
                {
                    bool _3978 = any(_2901 < _3227.xy);
                    bool _3987;
                    if (!_3978)
                    {
                        _3987 = any(_2901 >= _3227.zw);
                    }
                    else
                    {
                        _3987 = _3978;
                    }
                    if (_3987)
                    {
                        _6256 = false;
                        break;
                    }
                    float2 _3995 = (_3227.zw - _3227.xy) * 0.5;
                    float2 _4001 = _2901 - (_3227.xy + _3995);
                    float _6255;
                    if (_4001.y < 0.0)
                    {
                        _6255 = (_4001.x < 0.0) ? _3769 : _3816;
                    }
                    else
                    {
                        _6255 = (_4001.x < 0.0) ? _3920 : _3873;
                    }
                    float2 _4039 = fast::max((abs(_4001) - _3995) + float2(_6255), float2(0.0));
                    _6256 = dot(_4039, _4039) <= (_6255 * _6255);
                    break;
                } while(false);
                if (!_6256)
                {
                    _6267 = false;
                    break;
                }
                if (_681 != 2)
                {
                    _6267 = true;
                    break;
                }
                int _1914 = in.m_453 + 18;
                int2 _4080 = int2(_63.get_width(), _63.get_height());
                int _4081 = _4080.x;
                uint4 _4095 = uint4((_63.read(uint2(int2(spvSMod(_1914, _4081), _1914 / _4081)), 0) * 255.0) + float4(0.5));
                float _4054 = as_type<float>(((_4095.x | (_4095.y << 8u)) | (_4095.z << 16u)) | (_4095.w << 24u));
                float _1919 = -_4054;
                float4 _1923 = _3227 + float4(_4054, _4054, _1919, _1919);
                float4 _1929 = fast::max(float4(_3769, _3816, _3873, _3920) - float4(_4054), float4(0.0));
                bool _6260;
                do
                {
                    float2 _4110 = _1923.xy;
                    bool _4112 = any(_2901 < _4110);
                    bool _4121;
                    if (!_4112)
                    {
                        _4121 = any(_2901 >= _1923.zw);
                    }
                    else
                    {
                        _4121 = _4112;
                    }
                    if (_4121)
                    {
                        _6260 = false;
                        break;
                    }
                    float2 _4129 = (_1923.zw - _4110) * 0.5;
                    float2 _4135 = _2901 - (_4110 + _4129);
                    float _6259;
                    if (_4135.y < 0.0)
                    {
                        float _6258;
                        if (_4135.x < 0.0)
                        {
                            _6258 = _1929.x;
                        }
                        else
                        {
                            _6258 = _1929.y;
                        }
                        _6259 = _6258;
                    }
                    else
                    {
                        float _6257;
                        if (_4135.x < 0.0)
                        {
                            _6257 = _1929.w;
                        }
                        else
                        {
                            _6257 = _1929.z;
                        }
                        _6259 = _6257;
                    }
                    float2 _4173 = fast::max((abs(_4135) - _4129) + float2(_6259), float2(0.0));
                    _6260 = dot(_4173, _4173) <= (_6259 * _6259);
                    break;
                } while(false);
                _6267 = !_6260;
                break;
            } while(false);
            if (_6267)
            {
                _6326 = _6211 + 0.25;
            }
            else
            {
                _6326 = _6211;
            }
        }
        if (_6211 == 0.0)
        {
            discard_fragment();
        }
        int _821 = in.m_453 + 2;
        int2 _4208 = int2(_63.get_width(), _63.get_height());
        int _4209 = _4208.x;
        uint4 _4223 = uint4((_63.read(uint2(int2(spvSMod(_821, _4209), _821 / _4209)), 0) * 255.0) + float4(0.5));
        int _824 = int(((_4223.x | (_4223.y << 8u)) | (_4223.z << 16u)) | (_4223.w << 24u));
        float4 _6223;
        do
        {
            int2 _4425 = int2(_63.get_width(), _63.get_height());
            int _4426 = _4425.x;
            uint4 _4440 = uint4((_63.read(uint2(int2(spvSMod(_824, _4426), _824 / _4426)), 0) * 255.0) + float4(0.5));
            int _4255 = int(((_4440.x | (_4440.y << 8u)) | (_4440.z << 16u)) | (_4440.w << 24u));
            if (_4255 == 0)
            {
                int _4260 = _824 + 1;
                int2 _4454 = int2(_63.get_width(), _63.get_height());
                int _4455 = _4454.x;
                _6223 = float4(uint4((_63.read(uint2(int2(spvSMod(_4260, _4455), _4260 / _4455)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            int _4265 = _824 + 1;
            int2 _4511 = int2(_63.get_width(), _63.get_height());
            int _4512 = _4511.x;
            uint4 _4526 = uint4((_63.read(uint2(int2(spvSMod(_4265, _4512), _4265 / _4512)), 0) * 255.0) + float4(0.5));
            int _4477 = _824 + 2;
            int2 _4558 = int2(_63.get_width(), _63.get_height());
            int _4559 = _4558.x;
            uint4 _4573 = uint4((_63.read(uint2(int2(spvSMod(_4477, _4559), _4477 / _4559)), 0) * 255.0) + float4(0.5));
            float2 _4267 = in.m_282 - float2(as_type<float>(((_4526.x | (_4526.y << 8u)) | (_4526.z << 16u)) | (_4526.w << 24u)), as_type<float>(((_4573.x | (_4573.y << 8u)) | (_4573.z << 16u)) | (_4573.w << 24u)));
            int _4269 = _824 + 3;
            int2 _4615 = int2(_63.get_width(), _63.get_height());
            int _4616 = _4615.x;
            uint4 _4630 = uint4((_63.read(uint2(int2(spvSMod(_4269, _4616), _4269 / _4616)), 0) * 255.0) + float4(0.5));
            float _4589 = as_type<float>(((_4630.x | (_4630.y << 8u)) | (_4630.z << 16u)) | (_4630.w << 24u));
            int _4581 = _824 + 4;
            int2 _4662 = int2(_63.get_width(), _63.get_height());
            int _4663 = _4662.x;
            uint4 _4677 = uint4((_63.read(uint2(int2(spvSMod(_4581, _4663), _4581 / _4663)), 0) * 255.0) + float4(0.5));
            float _6212;
            if (_4255 == 1)
            {
                _6212 = dot(_4267, float2(_4589, as_type<float>(((_4677.x | (_4677.y << 8u)) | (_4677.z << 16u)) | (_4677.w << 24u))));
            }
            else
            {
                float _6213;
                if (_4255 == 2)
                {
                    _6213 = length(_4267) * _4589;
                }
                else
                {
                    _6213 = fract(((precise::atan2(_4267.y, _4267.x) * 0.15915493667125701904296875) + 0.5) - _4589);
                }
                _6212 = _6213;
            }
            int _4301 = _824 + 5;
            int2 _4703 = int2(_63.get_width(), _63.get_height());
            int _4704 = _4703.x;
            uint4 _4718 = uint4((_63.read(uint2(int2(spvSMod(_4301, _4704), _4301 / _4704)), 0) * 255.0) + float4(0.5));
            int _4303 = int(((_4718.x | (_4718.y << 8u)) | (_4718.z << 16u)) | (_4718.w << 24u));
            float _6214;
            if (_4303 == 1)
            {
                _6214 = fract(_6212);
            }
            else
            {
                _6214 = _6212;
            }
            float _6215;
            if (_4303 == 2)
            {
                _6215 = 1.0 - abs(mod(_6214, 2.0) - 1.0);
            }
            else
            {
                _6215 = _6214;
            }
            int _4320 = _824 + 6;
            int2 _4744 = int2(_63.get_width(), _63.get_height());
            int _4745 = _4744.x;
            uint4 _4759 = uint4((_63.read(uint2(int2(spvSMod(_4320, _4745), _4320 / _4745)), 0) * 255.0) + float4(0.5));
            int _4322 = int(((_4759.x | (_4759.y << 8u)) | (_4759.z << 16u)) | (_4759.w << 24u));
            int _4324 = _824 + 7;
            if (_4322 == 0)
            {
                _6223 = float4(0.0);
                break;
            }
            if ((_4322 == 1) || (_6215 <= 0.0))
            {
                int _4336 = _824 + 8;
                int2 _4773 = int2(_63.get_width(), _63.get_height());
                int _4774 = _4773.x;
                _6223 = float4(uint4((_63.read(uint2(int2(spvSMod(_4336, _4774), _4336 / _4774)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            if (_6215 >= 1.0)
            {
                int _4346 = (_4324 + (2 * _4322)) - 1;
                int2 _4802 = int2(_63.get_width(), _63.get_height());
                int _4803 = _4802.x;
                _6223 = float4(uint4((_63.read(uint2(int2(spvSMod(_4346, _4803), _4346 / _4803)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            int _6218;
            _6218 = _4324;
            int _6216 = 1;
            for (;;)
            {
                bool _4354 = _6216 < (_4322 - 1);
                bool _4362;
                if (_4354)
                {
                    int _4358 = _6218 + 2;
                    int2 _4849 = int2(_63.get_width(), _63.get_height());
                    int _4850 = _4849.x;
                    uint4 _4864 = uint4((_63.read(uint2(int2(spvSMod(_4358, _4850), _4358 / _4850)), 0) * 255.0) + float4(0.5));
                    _4362 = _6215 > as_type<float>(((_4864.x | (_4864.y << 8u)) | (_4864.z << 16u)) | (_4864.w << 24u));
                }
                else
                {
                    _4362 = _4354;
                }
                if (_4362)
                {
                    _6218 += 2;
                    _6216++;
                    continue;
                }
                else
                {
                    break;
                }
            }
            int2 _4896 = int2(_63.get_width(), _63.get_height());
            int _4897 = _4896.x;
            uint4 _4911 = uint4((_63.read(uint2(int2(spvSMod(_6218, _4897), _6218 / _4897)), 0) * 255.0) + float4(0.5));
            float _4870 = as_type<float>(((_4911.x | (_4911.y << 8u)) | (_4911.z << 16u)) | (_4911.w << 24u));
            int _4373 = _6218 + 2;
            int2 _4943 = int2(_63.get_width(), _63.get_height());
            int _4944 = _4943.x;
            uint4 _4958 = uint4((_63.read(uint2(int2(spvSMod(_4373, _4944), _4373 / _4944)), 0) * 255.0) + float4(0.5));
            float _4917 = as_type<float>(((_4958.x | (_4958.y << 8u)) | (_4958.z << 16u)) | (_4958.w << 24u));
            int _4376 = _6218 + 1;
            int2 _4972 = int2(_63.get_width(), _63.get_height());
            int _4973 = _4972.x;
            int _4379 = _6218 + 3;
            int2 _5001 = int2(_63.get_width(), _63.get_height());
            int _5002 = _5001.x;
            float _6221;
            if (_4917 > _4870)
            {
                _6221 = fast::clamp((_6215 - _4870) / (_4917 - _4870), 0.0, 1.0);
            }
            else
            {
                _6221 = 0.0;
            }
            _6223 = mix(float4(uint4((_63.read(uint2(int2(spvSMod(_4376, _4973), _4376 / _4973)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_63.read(uint2(int2(spvSMod(_4379, _5002), _4379 / _5002)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_6221));
            break;
        } while(false);
        bool _828 = _681 == 4;
        float4 _6224;
        if (_828 || (_681 == 5))
        {
            int2 _5072 = int2(_63.get_width(), _63.get_height());
            int _5073 = _5072.x;
            uint4 _5087 = uint4((_63.read(uint2(int2(spvSMod(_777, _5073), _777 / _5073)), 0) * 255.0) + float4(0.5));
            int _5038 = in.m_453 + 11;
            int2 _5119 = int2(_63.get_width(), _63.get_height());
            int _5120 = _5119.x;
            uint4 _5134 = uint4((_63.read(uint2(int2(spvSMod(_5038, _5120), _5038 / _5120)), 0) * 255.0) + float4(0.5));
            int _5024 = in.m_453 + 12;
            int2 _5176 = int2(_63.get_width(), _63.get_height());
            int _5177 = _5176.x;
            uint4 _5191 = uint4((_63.read(uint2(int2(spvSMod(_5024, _5177), _5024 / _5177)), 0) * 255.0) + float4(0.5));
            int _5142 = in.m_453 + 13;
            int2 _5223 = int2(_63.get_width(), _63.get_height());
            int _5224 = _5223.x;
            uint4 _5238 = uint4((_63.read(uint2(int2(spvSMod(_5142, _5224), _5142 / _5224)), 0) * 255.0) + float4(0.5));
            float4 _5030 = float4(as_type<float>(((_5087.x | (_5087.y << 8u)) | (_5087.z << 16u)) | (_5087.w << 24u)), as_type<float>(((_5134.x | (_5134.y << 8u)) | (_5134.z << 16u)) | (_5134.w << 24u)), as_type<float>(((_5191.x | (_5191.y << 8u)) | (_5191.z << 16u)) | (_5191.w << 24u)), as_type<float>(((_5238.x | (_5238.y << 8u)) | (_5238.z << 16u)) | (_5238.w << 24u)));
            int _840 = in.m_453 + 14;
            int2 _5294 = int2(_63.get_width(), _63.get_height());
            int _5295 = _5294.x;
            uint4 _5309 = uint4((_63.read(uint2(int2(spvSMod(_840, _5295), _840 / _5295)), 0) * 255.0) + float4(0.5));
            int _5260 = in.m_453 + 15;
            int2 _5341 = int2(_63.get_width(), _63.get_height());
            int _5342 = _5341.x;
            uint4 _5356 = uint4((_63.read(uint2(int2(spvSMod(_5260, _5342), _5260 / _5342)), 0) * 255.0) + float4(0.5));
            int _5246 = in.m_453 + 16;
            int2 _5398 = int2(_63.get_width(), _63.get_height());
            int _5399 = _5398.x;
            uint4 _5413 = uint4((_63.read(uint2(int2(spvSMod(_5246, _5399), _5246 / _5399)), 0) * 255.0) + float4(0.5));
            int _5364 = in.m_453 + 17;
            int2 _5445 = int2(_63.get_width(), _63.get_height());
            int _5446 = _5445.x;
            uint4 _5460 = uint4((_63.read(uint2(int2(spvSMod(_5364, _5446), _5364 / _5446)), 0) * 255.0) + float4(0.5));
            float4 _5252 = float4(as_type<float>(((_5309.x | (_5309.y << 8u)) | (_5309.z << 16u)) | (_5309.w << 24u)), as_type<float>(((_5356.x | (_5356.y << 8u)) | (_5356.z << 16u)) | (_5356.w << 24u)), as_type<float>(((_5413.x | (_5413.y << 8u)) | (_5413.z << 16u)) | (_5413.w << 24u)), as_type<float>(((_5460.x | (_5460.y << 8u)) | (_5460.z << 16u)) | (_5460.w << 24u)));
            int _845 = in.m_453 + 4;
            int2 _5523 = int2(_63.get_width(), _63.get_height());
            int _5524 = _5523.x;
            uint4 _5538 = uint4((_63.read(uint2(int2(spvSMod(_845, _5524), _845 / _5524)), 0) * 255.0) + float4(0.5));
            int _5489 = in.m_453 + 5;
            int2 _5570 = int2(_63.get_width(), _63.get_height());
            int _5571 = _5570.x;
            uint4 _5585 = uint4((_63.read(uint2(int2(spvSMod(_5489, _5571), _5489 / _5571)), 0) * 255.0) + float4(0.5));
            int _5472 = in.m_453 + 6;
            int2 _5627 = int2(_63.get_width(), _63.get_height());
            int _5628 = _5627.x;
            uint4 _5642 = uint4((_63.read(uint2(int2(spvSMod(_5472, _5628), _5472 / _5628)), 0) * 255.0) + float4(0.5));
            int _5593 = in.m_453 + 7;
            int2 _5674 = int2(_63.get_width(), _63.get_height());
            int _5675 = _5674.x;
            uint4 _5689 = uint4((_63.read(uint2(int2(spvSMod(_5593, _5675), _5593 / _5675)), 0) * 255.0) + float4(0.5));
            int _5479 = in.m_453 + 8;
            int2 _5731 = int2(_63.get_width(), _63.get_height());
            int _5732 = _5731.x;
            uint4 _5746 = uint4((_63.read(uint2(int2(spvSMod(_5479, _5732), _5479 / _5732)), 0) * 255.0) + float4(0.5));
            int _5697 = in.m_453 + 9;
            int2 _5778 = int2(_63.get_width(), _63.get_height());
            int _5779 = _5778.x;
            uint4 _5793 = uint4((_63.read(uint2(int2(spvSMod(_5697, _5779), _5697 / _5779)), 0) * 255.0) + float4(0.5));
            float2 _852 = (((float2(as_type<float>(((_5538.x | (_5538.y << 8u)) | (_5538.z << 16u)) | (_5538.w << 24u)), as_type<float>(((_5585.x | (_5585.y << 8u)) | (_5585.z << 16u)) | (_5585.w << 24u))) * in.m_282.x) + (float2(as_type<float>(((_5642.x | (_5642.y << 8u)) | (_5642.z << 16u)) | (_5642.w << 24u)), as_type<float>(((_5689.x | (_5689.y << 8u)) | (_5689.z << 16u)) | (_5689.w << 24u))) * in.m_282.y)) + float2(as_type<float>(((_5746.x | (_5746.y << 8u)) | (_5746.z << 16u)) | (_5746.w << 24u)), as_type<float>(((_5793.x | (_5793.y << 8u)) | (_5793.z << 16u)) | (_5793.w << 24u)))) - _5030.xy;
            float4 _868 = _860.sample(_860Smplr, mix(_5252.xy, _5252.zw, _852 / (_5030.zw - _5030.xy)));
            float4 _6225;
            if (_828)
            {
                _6225 = _6223 * _868;
            }
            else
            {
                float4 _6204 = _6223;
                _6204.w = _6223.w * _868.w;
                _6225 = _6204;
            }
            _6224 = _6225;
        }
        else
        {
            _6224 = _6223;
        }
        int _889 = in.m_453 + 3;
        int2 _5825 = int2(_63.get_width(), _63.get_height());
        int _5826 = _5825.x;
        uint4 _5840 = uint4((_63.read(uint2(int2(spvSMod(_889, _5826), _889 / _5826)), 0) * 255.0) + float4(0.5));
        out.m_771 = float4(_6224.xyz, (_6224.w * as_type<float>(((_5840.x | (_5840.y << 8u)) | (_5840.z << 16u)) | (_5840.w << 24u))) * _6211);
        break;
    } while(false);
    return out;
}

