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

constant bool _10609 = {};

struct main0_out
{
    float4 m_963 [[color(0)]];
};

struct main0_in
{
    float2 m_292 [[user(locn0)]];
    int m_463 [[user(locn1)]];
};

fragment main0_out main0(main0_in in [[stage_in]], texture2d<float> _73 [[texture(0)]], texture2d<float> _1162 [[texture(1)]], sampler _73Smplr [[sampler(0)]], sampler _1162Smplr [[sampler(1)]])
{
    main0_out out = {};
    do
    {
        int2 _1250 = int2(_73.get_width(), _73.get_height());
        int _1251 = _1250.x;
        uint4 _1265 = uint4((_73.read(uint2(int2(spvSMod(in.m_463, _1251), in.m_463 / _1251)), 0) * 255.0) + float4(0.5));
        int _874 = int(((_1265.x | (_1265.y << 8u)) | (_1265.z << 16u)) | (_1265.w << 24u));
        bool _876 = _874 == 0;
        bool _885;
        if (_876)
        {
            int _880 = in.m_463 + 1;
            int2 _1291 = int2(_73.get_width(), _73.get_height());
            int _1292 = _1291.x;
            uint4 _1306 = uint4((_73.read(uint2(int2(spvSMod(_880, _1292), _880 / _1292)), 0) * 255.0) + float4(0.5));
            _885 = int(((_1306.x | (_1306.y << 8u)) | (_1306.z << 16u)) | (_1306.w << 24u)) == 0;
        }
        else
        {
            _885 = _876;
        }
        if (_885)
        {
            int _890 = in.m_463 + 2;
            int2 _1332 = int2(_73.get_width(), _73.get_height());
            int _1333 = _1332.x;
            uint4 _1347 = uint4((_73.read(uint2(int2(spvSMod(_890, _1333), _890 / _1333)), 0) * 255.0) + float4(0.5));
            int _893 = int(((_1347.x | (_1347.y << 8u)) | (_1347.z << 16u)) | (_1347.w << 24u));
            int2 _1373 = int2(_73.get_width(), _73.get_height());
            int _1374 = _1373.x;
            uint4 _1388 = uint4((_73.read(uint2(int2(spvSMod(_893, _1374), _893 / _1374)), 0) * 255.0) + float4(0.5));
            if (int(((_1388.x | (_1388.y << 8u)) | (_1388.z << 16u)) | (_1388.w << 24u)) == 0)
            {
                int _903 = in.m_463 + 10;
                int2 _1444 = int2(_73.get_width(), _73.get_height());
                int _1445 = _1444.x;
                uint4 _1459 = uint4((_73.read(uint2(int2(spvSMod(_903, _1445), _903 / _1445)), 0) * 255.0) + float4(0.5));
                int _1410 = in.m_463 + 11;
                int2 _1491 = int2(_73.get_width(), _73.get_height());
                int _1492 = _1491.x;
                uint4 _1506 = uint4((_73.read(uint2(int2(spvSMod(_1410, _1492), _1410 / _1492)), 0) * 255.0) + float4(0.5));
                int _1396 = in.m_463 + 12;
                int2 _1548 = int2(_73.get_width(), _73.get_height());
                int _1549 = _1548.x;
                uint4 _1563 = uint4((_73.read(uint2(int2(spvSMod(_1396, _1549), _1396 / _1549)), 0) * 255.0) + float4(0.5));
                int _1514 = in.m_463 + 13;
                int2 _1595 = int2(_73.get_width(), _73.get_height());
                int _1596 = _1595.x;
                uint4 _1610 = uint4((_73.read(uint2(int2(spvSMod(_1514, _1596), _1514 / _1596)), 0) * 255.0) + float4(0.5));
                float4 _1402 = float4(as_type<float>(((_1459.x | (_1459.y << 8u)) | (_1459.z << 16u)) | (_1459.w << 24u)), as_type<float>(((_1506.x | (_1506.y << 8u)) | (_1506.z << 16u)) | (_1506.w << 24u)), as_type<float>(((_1563.x | (_1563.y << 8u)) | (_1563.z << 16u)) | (_1563.w << 24u)), as_type<float>(((_1610.x | (_1610.y << 8u)) | (_1610.z << 16u)) | (_1610.w << 24u)));
                int _908 = in.m_463 + 4;
                int2 _1673 = int2(_73.get_width(), _73.get_height());
                int _1674 = _1673.x;
                uint4 _1688 = uint4((_73.read(uint2(int2(spvSMod(_908, _1674), _908 / _1674)), 0) * 255.0) + float4(0.5));
                int _1639 = in.m_463 + 5;
                int2 _1720 = int2(_73.get_width(), _73.get_height());
                int _1721 = _1720.x;
                uint4 _1735 = uint4((_73.read(uint2(int2(spvSMod(_1639, _1721), _1639 / _1721)), 0) * 255.0) + float4(0.5));
                int _1622 = in.m_463 + 6;
                int2 _1777 = int2(_73.get_width(), _73.get_height());
                int _1778 = _1777.x;
                uint4 _1792 = uint4((_73.read(uint2(int2(spvSMod(_1622, _1778), _1622 / _1778)), 0) * 255.0) + float4(0.5));
                int _1743 = in.m_463 + 7;
                int2 _1824 = int2(_73.get_width(), _73.get_height());
                int _1825 = _1824.x;
                uint4 _1839 = uint4((_73.read(uint2(int2(spvSMod(_1743, _1825), _1743 / _1825)), 0) * 255.0) + float4(0.5));
                int _1629 = in.m_463 + 8;
                int2 _1881 = int2(_73.get_width(), _73.get_height());
                int _1882 = _1881.x;
                uint4 _1896 = uint4((_73.read(uint2(int2(spvSMod(_1629, _1882), _1629 / _1882)), 0) * 255.0) + float4(0.5));
                int _1847 = in.m_463 + 9;
                int2 _1928 = int2(_73.get_width(), _73.get_height());
                int _1929 = _1928.x;
                uint4 _1943 = uint4((_73.read(uint2(int2(spvSMod(_1847, _1929), _1847 / _1929)), 0) * 255.0) + float4(0.5));
                float2 _1631 = ((float2(as_type<float>(((_1688.x | (_1688.y << 8u)) | (_1688.z << 16u)) | (_1688.w << 24u)), as_type<float>(((_1735.x | (_1735.y << 8u)) | (_1735.z << 16u)) | (_1735.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_1792.x | (_1792.y << 8u)) | (_1792.z << 16u)) | (_1792.w << 24u)), as_type<float>(((_1839.x | (_1839.y << 8u)) | (_1839.z << 16u)) | (_1839.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_1896.x | (_1896.y << 8u)) | (_1896.z << 16u)) | (_1896.w << 24u)), as_type<float>(((_1943.x | (_1943.y << 8u)) | (_1943.z << 16u)) | (_1943.w << 24u)));
                bool _917 = all(_1631 >= _1402.xy);
                bool _925;
                if (_917)
                {
                    _925 = all(_1631 < _1402.zw);
                }
                else
                {
                    _925 = _917;
                }
                if (_925)
                {
                    int _930 = _893 + 1;
                    int2 _1957 = int2(_73.get_width(), _73.get_height());
                    int _1958 = _1957.x;
                    float4 _1951 = float4(uint4((_73.read(uint2(int2(spvSMod(_930, _1958), _930 / _1958)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                    float2 _947 = fast::clamp(fast::min(_1631 - _1402.xy, _1402.zw - _1631) + float2(0.5), float2(0.0), float2(1.0));
                    int _949 = in.m_463 + 3;
                    int2 _2004 = int2(_73.get_width(), _73.get_height());
                    int _2005 = _2004.x;
                    uint4 _2019 = uint4((_73.read(uint2(int2(spvSMod(_949, _2005), _949 / _2005)), 0) * 255.0) + float4(0.5));
                    _1951.w = _1951.w * ((as_type<float>(((_2019.x | (_2019.y << 8u)) | (_2019.z << 16u)) | (_2019.w << 24u)) * _947.x) * _947.y);
                    out.m_963 = _1951;
                    break;
                }
                discard_fragment();
            }
        }
        int _969 = in.m_463 + 10;
        if (_874 == 2)
        {
            int _976 = in.m_463 + 4;
            int2 _2082 = int2(_73.get_width(), _73.get_height());
            int _2083 = _2082.x;
            uint4 _2097 = uint4((_73.read(uint2(int2(spvSMod(_976, _2083), _976 / _2083)), 0) * 255.0) + float4(0.5));
            int _2048 = in.m_463 + 5;
            int2 _2129 = int2(_73.get_width(), _73.get_height());
            int _2130 = _2129.x;
            uint4 _2144 = uint4((_73.read(uint2(int2(spvSMod(_2048, _2130), _2048 / _2130)), 0) * 255.0) + float4(0.5));
            int _2031 = in.m_463 + 6;
            int2 _2186 = int2(_73.get_width(), _73.get_height());
            int _2187 = _2186.x;
            uint4 _2201 = uint4((_73.read(uint2(int2(spvSMod(_2031, _2187), _2031 / _2187)), 0) * 255.0) + float4(0.5));
            int _2152 = in.m_463 + 7;
            int2 _2233 = int2(_73.get_width(), _73.get_height());
            int _2234 = _2233.x;
            uint4 _2248 = uint4((_73.read(uint2(int2(spvSMod(_2152, _2234), _2152 / _2234)), 0) * 255.0) + float4(0.5));
            int _2038 = in.m_463 + 8;
            int2 _2290 = int2(_73.get_width(), _73.get_height());
            int _2291 = _2290.x;
            uint4 _2305 = uint4((_73.read(uint2(int2(spvSMod(_2038, _2291), _2038 / _2291)), 0) * 255.0) + float4(0.5));
            int _2256 = in.m_463 + 9;
            int2 _2337 = int2(_73.get_width(), _73.get_height());
            int _2338 = _2337.x;
            uint4 _2352 = uint4((_73.read(uint2(int2(spvSMod(_2256, _2338), _2256 / _2338)), 0) * 255.0) + float4(0.5));
            float2 _2040 = ((float2(as_type<float>(((_2097.x | (_2097.y << 8u)) | (_2097.z << 16u)) | (_2097.w << 24u)), as_type<float>(((_2144.x | (_2144.y << 8u)) | (_2144.z << 16u)) | (_2144.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_2201.x | (_2201.y << 8u)) | (_2201.z << 16u)) | (_2201.w << 24u)), as_type<float>(((_2248.x | (_2248.y << 8u)) | (_2248.z << 16u)) | (_2248.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_2305.x | (_2305.y << 8u)) | (_2305.z << 16u)) | (_2305.w << 24u)), as_type<float>(((_2352.x | (_2352.y << 8u)) | (_2352.z << 16u)) | (_2352.w << 24u)));
            bool _10717;
            do
            {
                int _2379 = in.m_463 + 1;
                int2 _2528 = int2(_73.get_width(), _73.get_height());
                int _2529 = _2528.x;
                uint4 _2543 = uint4((_73.read(uint2(int2(spvSMod(_2379, _2529), _2379 / _2529)), 0) * 255.0) + float4(0.5));
                int _2381 = int(((_2543.x | (_2543.y << 8u)) | (_2543.z << 16u)) | (_2543.w << 24u));
                bool _10707;
                bool _10718;
                int _10691 = _2381;
                for (;;)
                {
                    if (_10691 != 0)
                    {
                        int _2388 = _10691 + 2;
                        int2 _2606 = int2(_73.get_width(), _73.get_height());
                        int _2607 = _2606.x;
                        uint4 _2621 = uint4((_73.read(uint2(int2(spvSMod(_2388, _2607), _2388 / _2607)), 0) * 255.0) + float4(0.5));
                        int _2572 = _10691 + 3;
                        int2 _2653 = int2(_73.get_width(), _73.get_height());
                        int _2654 = _2653.x;
                        uint4 _2668 = uint4((_73.read(uint2(int2(spvSMod(_2572, _2654), _2572 / _2654)), 0) * 255.0) + float4(0.5));
                        int _2555 = _10691 + 4;
                        int2 _2710 = int2(_73.get_width(), _73.get_height());
                        int _2711 = _2710.x;
                        uint4 _2725 = uint4((_73.read(uint2(int2(spvSMod(_2555, _2711), _2555 / _2711)), 0) * 255.0) + float4(0.5));
                        int _2676 = _10691 + 5;
                        int2 _2757 = int2(_73.get_width(), _73.get_height());
                        int _2758 = _2757.x;
                        uint4 _2772 = uint4((_73.read(uint2(int2(spvSMod(_2676, _2758), _2676 / _2758)), 0) * 255.0) + float4(0.5));
                        int _2562 = _10691 + 6;
                        int2 _2814 = int2(_73.get_width(), _73.get_height());
                        int _2815 = _2814.x;
                        uint4 _2829 = uint4((_73.read(uint2(int2(spvSMod(_2562, _2815), _2562 / _2815)), 0) * 255.0) + float4(0.5));
                        int _2780 = _10691 + 7;
                        int2 _2861 = int2(_73.get_width(), _73.get_height());
                        int _2862 = _2861.x;
                        uint4 _2876 = uint4((_73.read(uint2(int2(spvSMod(_2780, _2862), _2780 / _2862)), 0) * 255.0) + float4(0.5));
                        float2 _2564 = ((float2(as_type<float>(((_2621.x | (_2621.y << 8u)) | (_2621.z << 16u)) | (_2621.w << 24u)), as_type<float>(((_2668.x | (_2668.y << 8u)) | (_2668.z << 16u)) | (_2668.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_2725.x | (_2725.y << 8u)) | (_2725.z << 16u)) | (_2725.w << 24u)), as_type<float>(((_2772.x | (_2772.y << 8u)) | (_2772.z << 16u)) | (_2772.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_2829.x | (_2829.y << 8u)) | (_2829.z << 16u)) | (_2829.w << 24u)), as_type<float>(((_2876.x | (_2876.y << 8u)) | (_2876.z << 16u)) | (_2876.w << 24u)));
                        int _2392 = _10691 + 1;
                        int2 _2902 = int2(_73.get_width(), _73.get_height());
                        int _2903 = _2902.x;
                        uint4 _2917 = uint4((_73.read(uint2(int2(spvSMod(_2392, _2903), _2392 / _2903)), 0) * 255.0) + float4(0.5));
                        if (int(((_2917.x | (_2917.y << 8u)) | (_2917.z << 16u)) | (_2917.w << 24u)) == 1)
                        {
                            int _2398 = _10691 + 9;
                            int2 _2943 = int2(_73.get_width(), _73.get_height());
                            int _2944 = _2943.x;
                            uint4 _2958 = uint4((_73.read(uint2(int2(spvSMod(_2398, _2944), _2398 / _2944)), 0) * 255.0) + float4(0.5));
                            int _2400 = int(((_2958.x | (_2958.y << 8u)) | (_2958.z << 16u)) | (_2958.w << 24u));
                            int _2402 = _10691 + 10;
                            int _10698;
                            _10698 = 0;
                            int _10783;
                            for (int _10696 = _2402; _10696 < (_2402 + (_2400 * 4)); _10698 = _10783, _10696 += 4)
                            {
                                int2 _3014 = int2(_73.get_width(), _73.get_height());
                                int _3015 = _3014.x;
                                uint4 _3029 = uint4((_73.read(uint2(int2(spvSMod(_10696, _3015), _10696 / _3015)), 0) * 255.0) + float4(0.5));
                                float _2988 = as_type<float>(((_3029.x | (_3029.y << 8u)) | (_3029.z << 16u)) | (_3029.w << 24u));
                                int _2980 = _10696 + 1;
                                int2 _3061 = int2(_73.get_width(), _73.get_height());
                                int _3062 = _3061.x;
                                uint4 _3076 = uint4((_73.read(uint2(int2(spvSMod(_2980, _3062), _2980 / _3062)), 0) * 255.0) + float4(0.5));
                                float _3035 = as_type<float>(((_3076.x | (_3076.y << 8u)) | (_3076.z << 16u)) | (_3076.w << 24u));
                                int _2966 = _10696 + 2;
                                int2 _3118 = int2(_73.get_width(), _73.get_height());
                                int _3119 = _3118.x;
                                uint4 _3133 = uint4((_73.read(uint2(int2(spvSMod(_2966, _3119), _2966 / _3119)), 0) * 255.0) + float4(0.5));
                                int _3084 = _10696 + 3;
                                int2 _3165 = int2(_73.get_width(), _73.get_height());
                                int _3166 = _3165.x;
                                uint4 _3180 = uint4((_73.read(uint2(int2(spvSMod(_3084, _3166), _3084 / _3166)), 0) * 255.0) + float4(0.5));
                                float _3139 = as_type<float>(((_3180.x | (_3180.y << 8u)) | (_3180.z << 16u)) | (_3180.w << 24u));
                                bool _2425 = (_3035 <= _2564.y) != (_3139 <= _2564.y);
                                bool _2451;
                                if (_2425)
                                {
                                    _2451 = (_2988 + (((_2564.y - _3035) * (as_type<float>(((_3133.x | (_3133.y << 8u)) | (_3133.z << 16u)) | (_3133.w << 24u)) - _2988)) / (_3139 - _3035))) > _2564.x;
                                }
                                else
                                {
                                    _2451 = _2425;
                                }
                                if (_2451)
                                {
                                    _10783 = _10698 + ((_3139 > _3035) ? 1 : (-1));
                                }
                                else
                                {
                                    _10783 = _10698;
                                }
                            }
                            int _2467 = _10691 + 8;
                            int2 _3206 = int2(_73.get_width(), _73.get_height());
                            int _3207 = _3206.x;
                            uint4 _3221 = uint4((_73.read(uint2(int2(spvSMod(_2467, _3207), _2467 / _3207)), 0) * 255.0) + float4(0.5));
                            bool _10699;
                            if ((((_3221.x | (_3221.y << 8u)) | (_3221.z << 16u)) | (_3221.w << 24u)) == 0u)
                            {
                                _10699 = _10698 == 0;
                            }
                            else
                            {
                                _10699 = (_10698 & 1) == 0;
                            }
                            if (_10699)
                            {
                                _10718 = false;
                                _10707 = true;
                                break;
                            }
                        }
                        else
                        {
                            int _2483 = _10691 + 8;
                            int2 _3277 = int2(_73.get_width(), _73.get_height());
                            int _3278 = _3277.x;
                            uint4 _3292 = uint4((_73.read(uint2(int2(spvSMod(_2483, _3278), _2483 / _3278)), 0) * 255.0) + float4(0.5));
                            int _3243 = _10691 + 9;
                            int2 _3324 = int2(_73.get_width(), _73.get_height());
                            int _3325 = _3324.x;
                            uint4 _3339 = uint4((_73.read(uint2(int2(spvSMod(_3243, _3325), _3243 / _3325)), 0) * 255.0) + float4(0.5));
                            int _3229 = _10691 + 10;
                            int2 _3381 = int2(_73.get_width(), _73.get_height());
                            int _3382 = _3381.x;
                            uint4 _3396 = uint4((_73.read(uint2(int2(spvSMod(_3229, _3382), _3229 / _3382)), 0) * 255.0) + float4(0.5));
                            int _3347 = _10691 + 11;
                            int2 _3428 = int2(_73.get_width(), _73.get_height());
                            int _3429 = _3428.x;
                            uint4 _3443 = uint4((_73.read(uint2(int2(spvSMod(_3347, _3429), _3347 / _3429)), 0) * 255.0) + float4(0.5));
                            float4 _3235 = float4(as_type<float>(((_3292.x | (_3292.y << 8u)) | (_3292.z << 16u)) | (_3292.w << 24u)), as_type<float>(((_3339.x | (_3339.y << 8u)) | (_3339.z << 16u)) | (_3339.w << 24u)), as_type<float>(((_3396.x | (_3396.y << 8u)) | (_3396.z << 16u)) | (_3396.w << 24u)), as_type<float>(((_3443.x | (_3443.y << 8u)) | (_3443.z << 16u)) | (_3443.w << 24u)));
                            int _2486 = _10691 + 12;
                            int2 _3499 = int2(_73.get_width(), _73.get_height());
                            int _3500 = _3499.x;
                            uint4 _3514 = uint4((_73.read(uint2(int2(spvSMod(_2486, _3500), _2486 / _3500)), 0) * 255.0) + float4(0.5));
                            int _3465 = _10691 + 13;
                            int2 _3546 = int2(_73.get_width(), _73.get_height());
                            int _3547 = _3546.x;
                            uint4 _3561 = uint4((_73.read(uint2(int2(spvSMod(_3465, _3547), _3465 / _3547)), 0) * 255.0) + float4(0.5));
                            int _3451 = _10691 + 14;
                            int2 _3603 = int2(_73.get_width(), _73.get_height());
                            int _3604 = _3603.x;
                            uint4 _3618 = uint4((_73.read(uint2(int2(spvSMod(_3451, _3604), _3451 / _3604)), 0) * 255.0) + float4(0.5));
                            int _3569 = _10691 + 15;
                            int2 _3650 = int2(_73.get_width(), _73.get_height());
                            int _3651 = _3650.x;
                            uint4 _3665 = uint4((_73.read(uint2(int2(spvSMod(_3569, _3651), _3569 / _3651)), 0) * 255.0) + float4(0.5));
                            bool _10695;
                            do
                            {
                                bool _3682 = any(_2564 < _3235.xy);
                                bool _3691;
                                if (!_3682)
                                {
                                    _3691 = any(_2564 >= _3235.zw);
                                }
                                else
                                {
                                    _3691 = _3682;
                                }
                                if (_3691)
                                {
                                    _10695 = false;
                                    break;
                                }
                                float2 _3699 = (_3235.zw - _3235.xy) * 0.5;
                                float2 _3705 = _2564 - (_3235.xy + _3699);
                                float _10694;
                                if (_3705.y < 0.0)
                                {
                                    _10694 = (_3705.x < 0.0) ? as_type<float>(((_3514.x | (_3514.y << 8u)) | (_3514.z << 16u)) | (_3514.w << 24u)) : as_type<float>(((_3561.x | (_3561.y << 8u)) | (_3561.z << 16u)) | (_3561.w << 24u));
                                }
                                else
                                {
                                    _10694 = (_3705.x < 0.0) ? as_type<float>(((_3665.x | (_3665.y << 8u)) | (_3665.z << 16u)) | (_3665.w << 24u)) : as_type<float>(((_3618.x | (_3618.y << 8u)) | (_3618.z << 16u)) | (_3618.w << 24u));
                                }
                                float2 _3743 = fast::max((abs(_3705) - _3699) + float2(_10694), float2(0.0));
                                _10695 = dot(_3743, _3743) <= (_10694 * _10694);
                                break;
                            } while(false);
                            if (!_10695)
                            {
                                _10718 = false;
                                _10707 = true;
                                break;
                            }
                        }
                        int2 _3778 = int2(_73.get_width(), _73.get_height());
                        int _3779 = _3778.x;
                        uint4 _3793 = uint4((_73.read(uint2(int2(spvSMod(_10691, _3779), _10691 / _3779)), 0) * 255.0) + float4(0.5));
                        _10691 = int(((_3793.x | (_3793.y << 8u)) | (_3793.z << 16u)) | (_3793.w << 24u));
                        continue;
                    }
                    else
                    {
                        _10718 = _10609;
                        _10707 = false;
                        break;
                    }
                }
                if (_10707)
                {
                    _10717 = _10718;
                    break;
                }
                _10717 = true;
                break;
            } while(false);
            if (_10717)
            {
                int2 _3849 = int2(_73.get_width(), _73.get_height());
                int _3850 = _3849.x;
                uint4 _3864 = uint4((_73.read(uint2(int2(spvSMod(_969, _3850), _969 / _3850)), 0) * 255.0) + float4(0.5));
                int _3815 = in.m_463 + 11;
                int2 _3896 = int2(_73.get_width(), _73.get_height());
                int _3897 = _3896.x;
                uint4 _3911 = uint4((_73.read(uint2(int2(spvSMod(_3815, _3897), _3815 / _3897)), 0) * 255.0) + float4(0.5));
                int _3801 = in.m_463 + 12;
                int2 _3953 = int2(_73.get_width(), _73.get_height());
                int _3954 = _3953.x;
                uint4 _3968 = uint4((_73.read(uint2(int2(spvSMod(_3801, _3954), _3801 / _3954)), 0) * 255.0) + float4(0.5));
                int _3919 = in.m_463 + 13;
                int2 _4000 = int2(_73.get_width(), _73.get_height());
                int _4001 = _4000.x;
                uint4 _4015 = uint4((_73.read(uint2(int2(spvSMod(_3919, _4001), _3919 / _4001)), 0) * 255.0) + float4(0.5));
                float4 _3807 = float4(as_type<float>(((_3864.x | (_3864.y << 8u)) | (_3864.z << 16u)) | (_3864.w << 24u)), as_type<float>(((_3911.x | (_3911.y << 8u)) | (_3911.z << 16u)) | (_3911.w << 24u)), as_type<float>(((_3968.x | (_3968.y << 8u)) | (_3968.z << 16u)) | (_3968.w << 24u)), as_type<float>(((_4015.x | (_4015.y << 8u)) | (_4015.z << 16u)) | (_4015.w << 24u)));
                int _992 = in.m_463 + 14;
                int2 _4071 = int2(_73.get_width(), _73.get_height());
                int _4072 = _4071.x;
                uint4 _4086 = uint4((_73.read(uint2(int2(spvSMod(_992, _4072), _992 / _4072)), 0) * 255.0) + float4(0.5));
                float _4045 = as_type<float>(((_4086.x | (_4086.y << 8u)) | (_4086.z << 16u)) | (_4086.w << 24u));
                int _4037 = in.m_463 + 15;
                int2 _4118 = int2(_73.get_width(), _73.get_height());
                int _4119 = _4118.x;
                uint4 _4133 = uint4((_73.read(uint2(int2(spvSMod(_4037, _4119), _4037 / _4119)), 0) * 255.0) + float4(0.5));
                float _4092 = as_type<float>(((_4133.x | (_4133.y << 8u)) | (_4133.z << 16u)) | (_4133.w << 24u));
                int _4023 = in.m_463 + 16;
                int2 _4175 = int2(_73.get_width(), _73.get_height());
                int _4176 = _4175.x;
                uint4 _4190 = uint4((_73.read(uint2(int2(spvSMod(_4023, _4176), _4023 / _4176)), 0) * 255.0) + float4(0.5));
                float _4149 = as_type<float>(((_4190.x | (_4190.y << 8u)) | (_4190.z << 16u)) | (_4190.w << 24u));
                int _4141 = in.m_463 + 17;
                int2 _4222 = int2(_73.get_width(), _73.get_height());
                int _4223 = _4222.x;
                uint4 _4237 = uint4((_73.read(uint2(int2(spvSMod(_4141, _4223), _4141 / _4223)), 0) * 255.0) + float4(0.5));
                float _4196 = as_type<float>(((_4237.x | (_4237.y << 8u)) | (_4237.z << 16u)) | (_4237.w << 24u));
                int _997 = in.m_463 + 18;
                int2 _4269 = int2(_73.get_width(), _73.get_height());
                int _4270 = _4269.x;
                uint4 _4284 = uint4((_73.read(uint2(int2(spvSMod(_997, _4270), _997 / _4270)), 0) * 255.0) + float4(0.5));
                float _4243 = as_type<float>(((_4284.x | (_4284.y << 8u)) | (_4284.z << 16u)) | (_4284.w << 24u));
                if (_4243 > 0.0)
                {
                    float2 _4299 = (_3807.zw - _3807.xy) * 0.5;
                    float2 _4305 = _2040 - (_3807.xy + _4299);
                    float _10732;
                    if (_4305.y < 0.0)
                    {
                        _10732 = (_4305.x < 0.0) ? _4045 : _4092;
                    }
                    else
                    {
                        _10732 = (_4305.x < 0.0) ? _4196 : _4149;
                    }
                    float2 _4341 = (abs(_4305) - _4299) + float2(_10732);
                    float _4354 = (length(fast::max(_4341, float2(0.0))) + fast::min(fast::max(_4341.x, _4341.y), 0.0)) - _10732;
                    float _1016 = -_4243;
                    float4 _1020 = _3807 + float4(_4243, _4243, _1016, _1016);
                    float4 _1026 = fast::max(float4(_4045, _4092, _4149, _4196) - float4(_4243), float4(0.0));
                    float2 _4367 = _1020.xy;
                    float2 _4369 = (_1020.zw - _4367) * 0.5;
                    float2 _4375 = _2040 - (_4367 + _4369);
                    float _10735;
                    if (_4375.y < 0.0)
                    {
                        float _10734;
                        if (_4375.x < 0.0)
                        {
                            _10734 = _1026.x;
                        }
                        else
                        {
                            _10734 = _1026.y;
                        }
                        _10735 = _10734;
                    }
                    else
                    {
                        float _10733;
                        if (_4375.x < 0.0)
                        {
                            _10733 = _1026.w;
                        }
                        else
                        {
                            _10733 = _1026.z;
                        }
                        _10735 = _10733;
                    }
                    float2 _4411 = (abs(_4375) - _4369) + float2(_10735);
                    float _1034 = fwidth(_4354);
                    float _1036 = fast::max(_1034, 9.9999997473787516355514526367188e-05);
                    float _1049 = fast::clamp(0.5 - (_4354 / _1036), 0.0, 1.0) * (1.0 - fast::clamp(0.5 - (((length(fast::max(_4411, float2(0.0))) + fast::min(fast::max(_4411.x, _4411.y), 0.0)) - _10735) / _1036), 0.0, 1.0));
                    if (_1049 > 0.0)
                    {
                        int _1056 = in.m_463 + 2;
                        int2 _4450 = int2(_73.get_width(), _73.get_height());
                        int _4451 = _4450.x;
                        uint4 _4465 = uint4((_73.read(uint2(int2(spvSMod(_1056, _4451), _1056 / _4451)), 0) * 255.0) + float4(0.5));
                        int _1059 = int(((_4465.x | (_4465.y << 8u)) | (_4465.z << 16u)) | (_4465.w << 24u));
                        float4 _10747;
                        do
                        {
                            int2 _4667 = int2(_73.get_width(), _73.get_height());
                            int _4668 = _4667.x;
                            uint4 _4682 = uint4((_73.read(uint2(int2(spvSMod(_1059, _4668), _1059 / _4668)), 0) * 255.0) + float4(0.5));
                            int _4497 = int(((_4682.x | (_4682.y << 8u)) | (_4682.z << 16u)) | (_4682.w << 24u));
                            if (_4497 == 0)
                            {
                                int _4502 = _1059 + 1;
                                int2 _4696 = int2(_73.get_width(), _73.get_height());
                                int _4697 = _4696.x;
                                _10747 = float4(uint4((_73.read(uint2(int2(spvSMod(_4502, _4697), _4502 / _4697)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                                break;
                            }
                            int _4507 = _1059 + 1;
                            int2 _4753 = int2(_73.get_width(), _73.get_height());
                            int _4754 = _4753.x;
                            uint4 _4768 = uint4((_73.read(uint2(int2(spvSMod(_4507, _4754), _4507 / _4754)), 0) * 255.0) + float4(0.5));
                            int _4719 = _1059 + 2;
                            int2 _4800 = int2(_73.get_width(), _73.get_height());
                            int _4801 = _4800.x;
                            uint4 _4815 = uint4((_73.read(uint2(int2(spvSMod(_4719, _4801), _4719 / _4801)), 0) * 255.0) + float4(0.5));
                            float2 _4509 = in.m_292 - float2(as_type<float>(((_4768.x | (_4768.y << 8u)) | (_4768.z << 16u)) | (_4768.w << 24u)), as_type<float>(((_4815.x | (_4815.y << 8u)) | (_4815.z << 16u)) | (_4815.w << 24u)));
                            int _4511 = _1059 + 3;
                            int2 _4857 = int2(_73.get_width(), _73.get_height());
                            int _4858 = _4857.x;
                            uint4 _4872 = uint4((_73.read(uint2(int2(spvSMod(_4511, _4858), _4511 / _4858)), 0) * 255.0) + float4(0.5));
                            float _4831 = as_type<float>(((_4872.x | (_4872.y << 8u)) | (_4872.z << 16u)) | (_4872.w << 24u));
                            int _4823 = _1059 + 4;
                            int2 _4904 = int2(_73.get_width(), _73.get_height());
                            int _4905 = _4904.x;
                            uint4 _4919 = uint4((_73.read(uint2(int2(spvSMod(_4823, _4905), _4823 / _4905)), 0) * 255.0) + float4(0.5));
                            float _10736;
                            if (_4497 == 1)
                            {
                                _10736 = dot(_4509, float2(_4831, as_type<float>(((_4919.x | (_4919.y << 8u)) | (_4919.z << 16u)) | (_4919.w << 24u))));
                            }
                            else
                            {
                                float _10737;
                                if (_4497 == 2)
                                {
                                    _10737 = length(_4509) * _4831;
                                }
                                else
                                {
                                    _10737 = fract(((precise::atan2(_4509.y, _4509.x) * 0.15915493667125701904296875) + 0.5) - _4831);
                                }
                                _10736 = _10737;
                            }
                            int _4543 = _1059 + 5;
                            int2 _4945 = int2(_73.get_width(), _73.get_height());
                            int _4946 = _4945.x;
                            uint4 _4960 = uint4((_73.read(uint2(int2(spvSMod(_4543, _4946), _4543 / _4946)), 0) * 255.0) + float4(0.5));
                            int _4545 = int(((_4960.x | (_4960.y << 8u)) | (_4960.z << 16u)) | (_4960.w << 24u));
                            float _10738;
                            if (_4545 == 1)
                            {
                                _10738 = fract(_10736);
                            }
                            else
                            {
                                _10738 = _10736;
                            }
                            float _10739;
                            if (_4545 == 2)
                            {
                                _10739 = 1.0 - abs(mod(_10738, 2.0) - 1.0);
                            }
                            else
                            {
                                _10739 = _10738;
                            }
                            int _4562 = _1059 + 6;
                            int2 _4986 = int2(_73.get_width(), _73.get_height());
                            int _4987 = _4986.x;
                            uint4 _5001 = uint4((_73.read(uint2(int2(spvSMod(_4562, _4987), _4562 / _4987)), 0) * 255.0) + float4(0.5));
                            int _4564 = int(((_5001.x | (_5001.y << 8u)) | (_5001.z << 16u)) | (_5001.w << 24u));
                            int _4566 = _1059 + 7;
                            if (_4564 == 0)
                            {
                                _10747 = float4(0.0);
                                break;
                            }
                            if ((_4564 == 1) || (_10739 <= 0.0))
                            {
                                int _4578 = _1059 + 8;
                                int2 _5015 = int2(_73.get_width(), _73.get_height());
                                int _5016 = _5015.x;
                                _10747 = float4(uint4((_73.read(uint2(int2(spvSMod(_4578, _5016), _4578 / _5016)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                                break;
                            }
                            if (_10739 >= 1.0)
                            {
                                int _4588 = (_4566 + (2 * _4564)) - 1;
                                int2 _5044 = int2(_73.get_width(), _73.get_height());
                                int _5045 = _5044.x;
                                _10747 = float4(uint4((_73.read(uint2(int2(spvSMod(_4588, _5045), _4588 / _5045)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                                break;
                            }
                            int _10742;
                            _10742 = _4566;
                            int _10740 = 1;
                            for (;;)
                            {
                                bool _4596 = _10740 < (_4564 - 1);
                                bool _4604;
                                if (_4596)
                                {
                                    int _4600 = _10742 + 2;
                                    int2 _5091 = int2(_73.get_width(), _73.get_height());
                                    int _5092 = _5091.x;
                                    uint4 _5106 = uint4((_73.read(uint2(int2(spvSMod(_4600, _5092), _4600 / _5092)), 0) * 255.0) + float4(0.5));
                                    _4604 = _10739 > as_type<float>(((_5106.x | (_5106.y << 8u)) | (_5106.z << 16u)) | (_5106.w << 24u));
                                }
                                else
                                {
                                    _4604 = _4596;
                                }
                                if (_4604)
                                {
                                    _10742 += 2;
                                    _10740++;
                                    continue;
                                }
                                else
                                {
                                    break;
                                }
                            }
                            int2 _5138 = int2(_73.get_width(), _73.get_height());
                            int _5139 = _5138.x;
                            uint4 _5153 = uint4((_73.read(uint2(int2(spvSMod(_10742, _5139), _10742 / _5139)), 0) * 255.0) + float4(0.5));
                            float _5112 = as_type<float>(((_5153.x | (_5153.y << 8u)) | (_5153.z << 16u)) | (_5153.w << 24u));
                            int _4615 = _10742 + 2;
                            int2 _5185 = int2(_73.get_width(), _73.get_height());
                            int _5186 = _5185.x;
                            uint4 _5200 = uint4((_73.read(uint2(int2(spvSMod(_4615, _5186), _4615 / _5186)), 0) * 255.0) + float4(0.5));
                            float _5159 = as_type<float>(((_5200.x | (_5200.y << 8u)) | (_5200.z << 16u)) | (_5200.w << 24u));
                            int _4618 = _10742 + 1;
                            int2 _5214 = int2(_73.get_width(), _73.get_height());
                            int _5215 = _5214.x;
                            int _4621 = _10742 + 3;
                            int2 _5243 = int2(_73.get_width(), _73.get_height());
                            int _5244 = _5243.x;
                            float _10745;
                            if (_5159 > _5112)
                            {
                                _10745 = fast::clamp((_10739 - _5112) / (_5159 - _5112), 0.0, 1.0);
                            }
                            else
                            {
                                _10745 = 0.0;
                            }
                            _10747 = mix(float4(uint4((_73.read(uint2(int2(spvSMod(_4618, _5215), _4618 / _5215)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_73.read(uint2(int2(spvSMod(_4621, _5244), _4621 / _5244)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_10745));
                            break;
                        } while(false);
                        int _1068 = in.m_463 + 3;
                        int2 _5290 = int2(_73.get_width(), _73.get_height());
                        int _5291 = _5290.x;
                        uint4 _5305 = uint4((_73.read(uint2(int2(spvSMod(_1068, _5291), _1068 / _5291)), 0) * 255.0) + float4(0.5));
                        out.m_963 = float4(_10747.xyz, (_10747.w * as_type<float>(((_5305.x | (_5305.y << 8u)) | (_5305.z << 16u)) | (_5305.w << 24u))) * _1049);
                        break;
                    }
                }
            }
            discard_fragment();
        }
        float _10552;
        _10552 = 0.0;
        bool _10603;
        float _10751;
        bool _10606;
        for (int _10551 = 0; _10551 < 4; _10606 = _10603, _10552 = _10751, _10551++)
        {
            float2 _1103 = in.m_292 + ((float2(float(_10551 & 1), float(_10551 >> 1)) * 0.5) - float2(0.25));
            bool _10632;
            do
            {
                do
                {
                    int _5517 = in.m_463 + 1;
                    int2 _5666 = int2(_73.get_width(), _73.get_height());
                    int _5667 = _5666.x;
                    uint4 _5681 = uint4((_73.read(uint2(int2(spvSMod(_5517, _5667), _5517 / _5667)), 0) * 255.0) + float4(0.5));
                    int _5519 = int(((_5681.x | (_5681.y << 8u)) | (_5681.z << 16u)) | (_5681.w << 24u));
                    bool _10593;
                    bool _10604;
                    int _10577 = _5519;
                    for (;;)
                    {
                        if (_10577 != 0)
                        {
                            int _5526 = _10577 + 2;
                            int2 _5744 = int2(_73.get_width(), _73.get_height());
                            int _5745 = _5744.x;
                            uint4 _5759 = uint4((_73.read(uint2(int2(spvSMod(_5526, _5745), _5526 / _5745)), 0) * 255.0) + float4(0.5));
                            int _5710 = _10577 + 3;
                            int2 _5791 = int2(_73.get_width(), _73.get_height());
                            int _5792 = _5791.x;
                            uint4 _5806 = uint4((_73.read(uint2(int2(spvSMod(_5710, _5792), _5710 / _5792)), 0) * 255.0) + float4(0.5));
                            int _5693 = _10577 + 4;
                            int2 _5848 = int2(_73.get_width(), _73.get_height());
                            int _5849 = _5848.x;
                            uint4 _5863 = uint4((_73.read(uint2(int2(spvSMod(_5693, _5849), _5693 / _5849)), 0) * 255.0) + float4(0.5));
                            int _5814 = _10577 + 5;
                            int2 _5895 = int2(_73.get_width(), _73.get_height());
                            int _5896 = _5895.x;
                            uint4 _5910 = uint4((_73.read(uint2(int2(spvSMod(_5814, _5896), _5814 / _5896)), 0) * 255.0) + float4(0.5));
                            int _5700 = _10577 + 6;
                            int2 _5952 = int2(_73.get_width(), _73.get_height());
                            int _5953 = _5952.x;
                            uint4 _5967 = uint4((_73.read(uint2(int2(spvSMod(_5700, _5953), _5700 / _5953)), 0) * 255.0) + float4(0.5));
                            int _5918 = _10577 + 7;
                            int2 _5999 = int2(_73.get_width(), _73.get_height());
                            int _6000 = _5999.x;
                            uint4 _6014 = uint4((_73.read(uint2(int2(spvSMod(_5918, _6000), _5918 / _6000)), 0) * 255.0) + float4(0.5));
                            float2 _5702 = ((float2(as_type<float>(((_5759.x | (_5759.y << 8u)) | (_5759.z << 16u)) | (_5759.w << 24u)), as_type<float>(((_5806.x | (_5806.y << 8u)) | (_5806.z << 16u)) | (_5806.w << 24u))) * _1103.x) + (float2(as_type<float>(((_5863.x | (_5863.y << 8u)) | (_5863.z << 16u)) | (_5863.w << 24u)), as_type<float>(((_5910.x | (_5910.y << 8u)) | (_5910.z << 16u)) | (_5910.w << 24u))) * _1103.y)) + float2(as_type<float>(((_5967.x | (_5967.y << 8u)) | (_5967.z << 16u)) | (_5967.w << 24u)), as_type<float>(((_6014.x | (_6014.y << 8u)) | (_6014.z << 16u)) | (_6014.w << 24u)));
                            int _5530 = _10577 + 1;
                            int2 _6040 = int2(_73.get_width(), _73.get_height());
                            int _6041 = _6040.x;
                            uint4 _6055 = uint4((_73.read(uint2(int2(spvSMod(_5530, _6041), _5530 / _6041)), 0) * 255.0) + float4(0.5));
                            if (int(((_6055.x | (_6055.y << 8u)) | (_6055.z << 16u)) | (_6055.w << 24u)) == 1)
                            {
                                int _5536 = _10577 + 9;
                                int2 _6081 = int2(_73.get_width(), _73.get_height());
                                int _6082 = _6081.x;
                                uint4 _6096 = uint4((_73.read(uint2(int2(spvSMod(_5536, _6082), _5536 / _6082)), 0) * 255.0) + float4(0.5));
                                int _5538 = int(((_6096.x | (_6096.y << 8u)) | (_6096.z << 16u)) | (_6096.w << 24u));
                                int _5540 = _10577 + 10;
                                int _10584;
                                _10584 = 0;
                                int _10754;
                                for (int _10582 = _5540; _10582 < (_5540 + (_5538 * 4)); _10584 = _10754, _10582 += 4)
                                {
                                    int2 _6152 = int2(_73.get_width(), _73.get_height());
                                    int _6153 = _6152.x;
                                    uint4 _6167 = uint4((_73.read(uint2(int2(spvSMod(_10582, _6153), _10582 / _6153)), 0) * 255.0) + float4(0.5));
                                    float _6126 = as_type<float>(((_6167.x | (_6167.y << 8u)) | (_6167.z << 16u)) | (_6167.w << 24u));
                                    int _6118 = _10582 + 1;
                                    int2 _6199 = int2(_73.get_width(), _73.get_height());
                                    int _6200 = _6199.x;
                                    uint4 _6214 = uint4((_73.read(uint2(int2(spvSMod(_6118, _6200), _6118 / _6200)), 0) * 255.0) + float4(0.5));
                                    float _6173 = as_type<float>(((_6214.x | (_6214.y << 8u)) | (_6214.z << 16u)) | (_6214.w << 24u));
                                    int _6104 = _10582 + 2;
                                    int2 _6256 = int2(_73.get_width(), _73.get_height());
                                    int _6257 = _6256.x;
                                    uint4 _6271 = uint4((_73.read(uint2(int2(spvSMod(_6104, _6257), _6104 / _6257)), 0) * 255.0) + float4(0.5));
                                    int _6222 = _10582 + 3;
                                    int2 _6303 = int2(_73.get_width(), _73.get_height());
                                    int _6304 = _6303.x;
                                    uint4 _6318 = uint4((_73.read(uint2(int2(spvSMod(_6222, _6304), _6222 / _6304)), 0) * 255.0) + float4(0.5));
                                    float _6277 = as_type<float>(((_6318.x | (_6318.y << 8u)) | (_6318.z << 16u)) | (_6318.w << 24u));
                                    bool _5563 = (_6173 <= _5702.y) != (_6277 <= _5702.y);
                                    bool _5589;
                                    if (_5563)
                                    {
                                        _5589 = (_6126 + (((_5702.y - _6173) * (as_type<float>(((_6271.x | (_6271.y << 8u)) | (_6271.z << 16u)) | (_6271.w << 24u)) - _6126)) / (_6277 - _6173))) > _5702.x;
                                    }
                                    else
                                    {
                                        _5589 = _5563;
                                    }
                                    if (_5589)
                                    {
                                        _10754 = _10584 + ((_6277 > _6173) ? 1 : (-1));
                                    }
                                    else
                                    {
                                        _10754 = _10584;
                                    }
                                }
                                int _5605 = _10577 + 8;
                                int2 _6344 = int2(_73.get_width(), _73.get_height());
                                int _6345 = _6344.x;
                                uint4 _6359 = uint4((_73.read(uint2(int2(spvSMod(_5605, _6345), _5605 / _6345)), 0) * 255.0) + float4(0.5));
                                bool _10585;
                                if ((((_6359.x | (_6359.y << 8u)) | (_6359.z << 16u)) | (_6359.w << 24u)) == 0u)
                                {
                                    _10585 = _10584 == 0;
                                }
                                else
                                {
                                    _10585 = (_10584 & 1) == 0;
                                }
                                if (_10585)
                                {
                                    _10604 = false;
                                    _10593 = true;
                                    break;
                                }
                            }
                            else
                            {
                                int _5621 = _10577 + 8;
                                int2 _6415 = int2(_73.get_width(), _73.get_height());
                                int _6416 = _6415.x;
                                uint4 _6430 = uint4((_73.read(uint2(int2(spvSMod(_5621, _6416), _5621 / _6416)), 0) * 255.0) + float4(0.5));
                                int _6381 = _10577 + 9;
                                int2 _6462 = int2(_73.get_width(), _73.get_height());
                                int _6463 = _6462.x;
                                uint4 _6477 = uint4((_73.read(uint2(int2(spvSMod(_6381, _6463), _6381 / _6463)), 0) * 255.0) + float4(0.5));
                                int _6367 = _10577 + 10;
                                int2 _6519 = int2(_73.get_width(), _73.get_height());
                                int _6520 = _6519.x;
                                uint4 _6534 = uint4((_73.read(uint2(int2(spvSMod(_6367, _6520), _6367 / _6520)), 0) * 255.0) + float4(0.5));
                                int _6485 = _10577 + 11;
                                int2 _6566 = int2(_73.get_width(), _73.get_height());
                                int _6567 = _6566.x;
                                uint4 _6581 = uint4((_73.read(uint2(int2(spvSMod(_6485, _6567), _6485 / _6567)), 0) * 255.0) + float4(0.5));
                                float4 _6373 = float4(as_type<float>(((_6430.x | (_6430.y << 8u)) | (_6430.z << 16u)) | (_6430.w << 24u)), as_type<float>(((_6477.x | (_6477.y << 8u)) | (_6477.z << 16u)) | (_6477.w << 24u)), as_type<float>(((_6534.x | (_6534.y << 8u)) | (_6534.z << 16u)) | (_6534.w << 24u)), as_type<float>(((_6581.x | (_6581.y << 8u)) | (_6581.z << 16u)) | (_6581.w << 24u)));
                                int _5624 = _10577 + 12;
                                int2 _6637 = int2(_73.get_width(), _73.get_height());
                                int _6638 = _6637.x;
                                uint4 _6652 = uint4((_73.read(uint2(int2(spvSMod(_5624, _6638), _5624 / _6638)), 0) * 255.0) + float4(0.5));
                                int _6603 = _10577 + 13;
                                int2 _6684 = int2(_73.get_width(), _73.get_height());
                                int _6685 = _6684.x;
                                uint4 _6699 = uint4((_73.read(uint2(int2(spvSMod(_6603, _6685), _6603 / _6685)), 0) * 255.0) + float4(0.5));
                                int _6589 = _10577 + 14;
                                int2 _6741 = int2(_73.get_width(), _73.get_height());
                                int _6742 = _6741.x;
                                uint4 _6756 = uint4((_73.read(uint2(int2(spvSMod(_6589, _6742), _6589 / _6742)), 0) * 255.0) + float4(0.5));
                                int _6707 = _10577 + 15;
                                int2 _6788 = int2(_73.get_width(), _73.get_height());
                                int _6789 = _6788.x;
                                uint4 _6803 = uint4((_73.read(uint2(int2(spvSMod(_6707, _6789), _6707 / _6789)), 0) * 255.0) + float4(0.5));
                                bool _10581;
                                do
                                {
                                    bool _6820 = any(_5702 < _6373.xy);
                                    bool _6829;
                                    if (!_6820)
                                    {
                                        _6829 = any(_5702 >= _6373.zw);
                                    }
                                    else
                                    {
                                        _6829 = _6820;
                                    }
                                    if (_6829)
                                    {
                                        _10581 = false;
                                        break;
                                    }
                                    float2 _6837 = (_6373.zw - _6373.xy) * 0.5;
                                    float2 _6843 = _5702 - (_6373.xy + _6837);
                                    float _10580;
                                    if (_6843.y < 0.0)
                                    {
                                        _10580 = (_6843.x < 0.0) ? as_type<float>(((_6652.x | (_6652.y << 8u)) | (_6652.z << 16u)) | (_6652.w << 24u)) : as_type<float>(((_6699.x | (_6699.y << 8u)) | (_6699.z << 16u)) | (_6699.w << 24u));
                                    }
                                    else
                                    {
                                        _10580 = (_6843.x < 0.0) ? as_type<float>(((_6803.x | (_6803.y << 8u)) | (_6803.z << 16u)) | (_6803.w << 24u)) : as_type<float>(((_6756.x | (_6756.y << 8u)) | (_6756.z << 16u)) | (_6756.w << 24u));
                                    }
                                    float2 _6881 = fast::max((abs(_6843) - _6837) + float2(_10580), float2(0.0));
                                    _10581 = dot(_6881, _6881) <= (_10580 * _10580);
                                    break;
                                } while(false);
                                if (!_10581)
                                {
                                    _10604 = false;
                                    _10593 = true;
                                    break;
                                }
                            }
                            int2 _6916 = int2(_73.get_width(), _73.get_height());
                            int _6917 = _6916.x;
                            uint4 _6931 = uint4((_73.read(uint2(int2(spvSMod(_10577, _6917), _10577 / _6917)), 0) * 255.0) + float4(0.5));
                            _10577 = int(((_6931.x | (_6931.y << 8u)) | (_6931.z << 16u)) | (_6931.w << 24u));
                            continue;
                        }
                        else
                        {
                            _10604 = _10606;
                            _10593 = false;
                            break;
                        }
                    }
                    if (_10593)
                    {
                        _10603 = _10604;
                        break;
                    }
                    _10603 = true;
                    break;
                } while(false);
                if (!_10603)
                {
                    _10632 = false;
                    break;
                }
                int _5341 = in.m_463 + 4;
                int2 _6994 = int2(_73.get_width(), _73.get_height());
                int _6995 = _6994.x;
                uint4 _7009 = uint4((_73.read(uint2(int2(spvSMod(_5341, _6995), _5341 / _6995)), 0) * 255.0) + float4(0.5));
                int _6960 = in.m_463 + 5;
                int2 _7041 = int2(_73.get_width(), _73.get_height());
                int _7042 = _7041.x;
                uint4 _7056 = uint4((_73.read(uint2(int2(spvSMod(_6960, _7042), _6960 / _7042)), 0) * 255.0) + float4(0.5));
                int _6943 = in.m_463 + 6;
                int2 _7098 = int2(_73.get_width(), _73.get_height());
                int _7099 = _7098.x;
                uint4 _7113 = uint4((_73.read(uint2(int2(spvSMod(_6943, _7099), _6943 / _7099)), 0) * 255.0) + float4(0.5));
                int _7064 = in.m_463 + 7;
                int2 _7145 = int2(_73.get_width(), _73.get_height());
                int _7146 = _7145.x;
                uint4 _7160 = uint4((_73.read(uint2(int2(spvSMod(_7064, _7146), _7064 / _7146)), 0) * 255.0) + float4(0.5));
                int _6950 = in.m_463 + 8;
                int2 _7202 = int2(_73.get_width(), _73.get_height());
                int _7203 = _7202.x;
                uint4 _7217 = uint4((_73.read(uint2(int2(spvSMod(_6950, _7203), _6950 / _7203)), 0) * 255.0) + float4(0.5));
                int _7168 = in.m_463 + 9;
                int2 _7249 = int2(_73.get_width(), _73.get_height());
                int _7250 = _7249.x;
                uint4 _7264 = uint4((_73.read(uint2(int2(spvSMod(_7168, _7250), _7168 / _7250)), 0) * 255.0) + float4(0.5));
                float2 _6952 = ((float2(as_type<float>(((_7009.x | (_7009.y << 8u)) | (_7009.z << 16u)) | (_7009.w << 24u)), as_type<float>(((_7056.x | (_7056.y << 8u)) | (_7056.z << 16u)) | (_7056.w << 24u))) * _1103.x) + (float2(as_type<float>(((_7113.x | (_7113.y << 8u)) | (_7113.z << 16u)) | (_7113.w << 24u)), as_type<float>(((_7160.x | (_7160.y << 8u)) | (_7160.z << 16u)) | (_7160.w << 24u))) * _1103.y)) + float2(as_type<float>(((_7217.x | (_7217.y << 8u)) | (_7217.z << 16u)) | (_7217.w << 24u)), as_type<float>(((_7264.x | (_7264.y << 8u)) | (_7264.z << 16u)) | (_7264.w << 24u)));
                int2 _7320 = int2(_73.get_width(), _73.get_height());
                int _7321 = _7320.x;
                uint4 _7335 = uint4((_73.read(uint2(int2(spvSMod(_969, _7321), _969 / _7321)), 0) * 255.0) + float4(0.5));
                int _7286 = in.m_463 + 11;
                int2 _7367 = int2(_73.get_width(), _73.get_height());
                int _7368 = _7367.x;
                uint4 _7382 = uint4((_73.read(uint2(int2(spvSMod(_7286, _7368), _7286 / _7368)), 0) * 255.0) + float4(0.5));
                int _7272 = in.m_463 + 12;
                int2 _7424 = int2(_73.get_width(), _73.get_height());
                int _7425 = _7424.x;
                uint4 _7439 = uint4((_73.read(uint2(int2(spvSMod(_7272, _7425), _7272 / _7425)), 0) * 255.0) + float4(0.5));
                int _7390 = in.m_463 + 13;
                int2 _7471 = int2(_73.get_width(), _73.get_height());
                int _7472 = _7471.x;
                uint4 _7486 = uint4((_73.read(uint2(int2(spvSMod(_7390, _7472), _7390 / _7472)), 0) * 255.0) + float4(0.5));
                float4 _7278 = float4(as_type<float>(((_7335.x | (_7335.y << 8u)) | (_7335.z << 16u)) | (_7335.w << 24u)), as_type<float>(((_7382.x | (_7382.y << 8u)) | (_7382.z << 16u)) | (_7382.w << 24u)), as_type<float>(((_7439.x | (_7439.y << 8u)) | (_7439.z << 16u)) | (_7439.w << 24u)), as_type<float>(((_7486.x | (_7486.y << 8u)) | (_7486.z << 16u)) | (_7486.w << 24u)));
                if (_874 == 3)
                {
                    int _5350 = in.m_463 + 16;
                    int _5352 = in.m_463 + 14;
                    int2 _7512 = int2(_73.get_width(), _73.get_height());
                    int _7513 = _7512.x;
                    uint4 _7527 = uint4((_73.read(uint2(int2(spvSMod(_5352, _7513), _5352 / _7513)), 0) * 255.0) + float4(0.5));
                    int _5356 = _5350 + (int(((_7527.x | (_7527.y << 8u)) | (_7527.z << 16u)) | (_7527.w << 24u)) * 4);
                    int _10627;
                    _10627 = 0;
                    int _10776;
                    for (int _10626 = _5350; _10626 < _5356; _10627 = _10776, _10626 += 4)
                    {
                        int2 _7583 = int2(_73.get_width(), _73.get_height());
                        int _7584 = _7583.x;
                        uint4 _7598 = uint4((_73.read(uint2(int2(spvSMod(_10626, _7584), _10626 / _7584)), 0) * 255.0) + float4(0.5));
                        float _7557 = as_type<float>(((_7598.x | (_7598.y << 8u)) | (_7598.z << 16u)) | (_7598.w << 24u));
                        int _7549 = _10626 + 1;
                        int2 _7630 = int2(_73.get_width(), _73.get_height());
                        int _7631 = _7630.x;
                        uint4 _7645 = uint4((_73.read(uint2(int2(spvSMod(_7549, _7631), _7549 / _7631)), 0) * 255.0) + float4(0.5));
                        float _7604 = as_type<float>(((_7645.x | (_7645.y << 8u)) | (_7645.z << 16u)) | (_7645.w << 24u));
                        int _7535 = _10626 + 2;
                        int2 _7687 = int2(_73.get_width(), _73.get_height());
                        int _7688 = _7687.x;
                        uint4 _7702 = uint4((_73.read(uint2(int2(spvSMod(_7535, _7688), _7535 / _7688)), 0) * 255.0) + float4(0.5));
                        int _7653 = _10626 + 3;
                        int2 _7734 = int2(_73.get_width(), _73.get_height());
                        int _7735 = _7734.x;
                        uint4 _7749 = uint4((_73.read(uint2(int2(spvSMod(_7653, _7735), _7653 / _7735)), 0) * 255.0) + float4(0.5));
                        float _7708 = as_type<float>(((_7749.x | (_7749.y << 8u)) | (_7749.z << 16u)) | (_7749.w << 24u));
                        bool _5377 = (_7604 <= _6952.y) != (_7708 <= _6952.y);
                        bool _5403;
                        if (_5377)
                        {
                            _5403 = (_7557 + (((_6952.y - _7604) * (as_type<float>(((_7702.x | (_7702.y << 8u)) | (_7702.z << 16u)) | (_7702.w << 24u)) - _7557)) / (_7708 - _7604))) > _6952.x;
                        }
                        else
                        {
                            _5403 = _5377;
                        }
                        if (_5403)
                        {
                            _10776 = _10627 + ((_7708 > _7604) ? 1 : (-1));
                        }
                        else
                        {
                            _10776 = _10627;
                        }
                    }
                    int _5419 = in.m_463 + 15;
                    int2 _7775 = int2(_73.get_width(), _73.get_height());
                    int _7776 = _7775.x;
                    uint4 _7790 = uint4((_73.read(uint2(int2(spvSMod(_5419, _7776), _5419 / _7776)), 0) * 255.0) + float4(0.5));
                    bool _10628;
                    if ((((_7790.x | (_7790.y << 8u)) | (_7790.z << 16u)) | (_7790.w << 24u)) == 0u)
                    {
                        _10628 = _10627 != 0;
                    }
                    else
                    {
                        _10628 = (_10627 & 1) != 0;
                    }
                    _10632 = _10628;
                    break;
                }
                if (((_874 == 4) || (_874 == 5)) || _876)
                {
                    bool _5445 = all(_6952 >= _7278.xy);
                    bool _5453;
                    if (_5445)
                    {
                        _5453 = all(_6952 < _7278.zw);
                    }
                    else
                    {
                        _5453 = _5445;
                    }
                    _10632 = _5453;
                    break;
                }
                int _5456 = in.m_463 + 14;
                int2 _7846 = int2(_73.get_width(), _73.get_height());
                int _7847 = _7846.x;
                uint4 _7861 = uint4((_73.read(uint2(int2(spvSMod(_5456, _7847), _5456 / _7847)), 0) * 255.0) + float4(0.5));
                float _7820 = as_type<float>(((_7861.x | (_7861.y << 8u)) | (_7861.z << 16u)) | (_7861.w << 24u));
                int _7812 = in.m_463 + 15;
                int2 _7893 = int2(_73.get_width(), _73.get_height());
                int _7894 = _7893.x;
                uint4 _7908 = uint4((_73.read(uint2(int2(spvSMod(_7812, _7894), _7812 / _7894)), 0) * 255.0) + float4(0.5));
                float _7867 = as_type<float>(((_7908.x | (_7908.y << 8u)) | (_7908.z << 16u)) | (_7908.w << 24u));
                int _7798 = in.m_463 + 16;
                int2 _7950 = int2(_73.get_width(), _73.get_height());
                int _7951 = _7950.x;
                uint4 _7965 = uint4((_73.read(uint2(int2(spvSMod(_7798, _7951), _7798 / _7951)), 0) * 255.0) + float4(0.5));
                float _7924 = as_type<float>(((_7965.x | (_7965.y << 8u)) | (_7965.z << 16u)) | (_7965.w << 24u));
                int _7916 = in.m_463 + 17;
                int2 _7997 = int2(_73.get_width(), _73.get_height());
                int _7998 = _7997.x;
                uint4 _8012 = uint4((_73.read(uint2(int2(spvSMod(_7916, _7998), _7916 / _7998)), 0) * 255.0) + float4(0.5));
                float _7971 = as_type<float>(((_8012.x | (_8012.y << 8u)) | (_8012.z << 16u)) | (_8012.w << 24u));
                bool _10621;
                do
                {
                    bool _8029 = any(_6952 < _7278.xy);
                    bool _8038;
                    if (!_8029)
                    {
                        _8038 = any(_6952 >= _7278.zw);
                    }
                    else
                    {
                        _8038 = _8029;
                    }
                    if (_8038)
                    {
                        _10621 = false;
                        break;
                    }
                    float2 _8046 = (_7278.zw - _7278.xy) * 0.5;
                    float2 _8052 = _6952 - (_7278.xy + _8046);
                    float _10620;
                    if (_8052.y < 0.0)
                    {
                        _10620 = (_8052.x < 0.0) ? _7820 : _7867;
                    }
                    else
                    {
                        _10620 = (_8052.x < 0.0) ? _7971 : _7924;
                    }
                    float2 _8090 = fast::max((abs(_8052) - _8046) + float2(_10620), float2(0.0));
                    _10621 = dot(_8090, _8090) <= (_10620 * _10620);
                    break;
                } while(false);
                if (!_10621)
                {
                    _10632 = false;
                    break;
                }
                if (_874 != 2)
                {
                    _10632 = true;
                    break;
                }
                int _5470 = in.m_463 + 18;
                int2 _8131 = int2(_73.get_width(), _73.get_height());
                int _8132 = _8131.x;
                uint4 _8146 = uint4((_73.read(uint2(int2(spvSMod(_5470, _8132), _5470 / _8132)), 0) * 255.0) + float4(0.5));
                float _8105 = as_type<float>(((_8146.x | (_8146.y << 8u)) | (_8146.z << 16u)) | (_8146.w << 24u));
                float _5475 = -_8105;
                float4 _5479 = _7278 + float4(_8105, _8105, _5475, _5475);
                float4 _5485 = fast::max(float4(_7820, _7867, _7924, _7971) - float4(_8105), float4(0.0));
                bool _10625;
                do
                {
                    float2 _8161 = _5479.xy;
                    bool _8163 = any(_6952 < _8161);
                    bool _8172;
                    if (!_8163)
                    {
                        _8172 = any(_6952 >= _5479.zw);
                    }
                    else
                    {
                        _8172 = _8163;
                    }
                    if (_8172)
                    {
                        _10625 = false;
                        break;
                    }
                    float2 _8180 = (_5479.zw - _8161) * 0.5;
                    float2 _8186 = _6952 - (_8161 + _8180);
                    float _10624;
                    if (_8186.y < 0.0)
                    {
                        float _10623;
                        if (_8186.x < 0.0)
                        {
                            _10623 = _5485.x;
                        }
                        else
                        {
                            _10623 = _5485.y;
                        }
                        _10624 = _10623;
                    }
                    else
                    {
                        float _10622;
                        if (_8186.x < 0.0)
                        {
                            _10622 = _5485.w;
                        }
                        else
                        {
                            _10622 = _5485.z;
                        }
                        _10624 = _10622;
                    }
                    float2 _8224 = fast::max((abs(_8186) - _8180) + float2(_10624), float2(0.0));
                    _10625 = dot(_8224, _8224) <= (_10624 * _10624);
                    break;
                } while(false);
                _10632 = !_10625;
                break;
            } while(false);
            if (_10632)
            {
                _10751 = _10552 + 0.25;
            }
            else
            {
                _10751 = _10552;
            }
        }
        if (_10552 == 0.0)
        {
            discard_fragment();
        }
        int _1123 = in.m_463 + 2;
        int2 _8259 = int2(_73.get_width(), _73.get_height());
        int _8260 = _8259.x;
        uint4 _8274 = uint4((_73.read(uint2(int2(spvSMod(_1123, _8260), _1123 / _8260)), 0) * 255.0) + float4(0.5));
        int _1126 = int(((_8274.x | (_8274.y << 8u)) | (_8274.z << 16u)) | (_8274.w << 24u));
        float4 _10564;
        do
        {
            int2 _8476 = int2(_73.get_width(), _73.get_height());
            int _8477 = _8476.x;
            uint4 _8491 = uint4((_73.read(uint2(int2(spvSMod(_1126, _8477), _1126 / _8477)), 0) * 255.0) + float4(0.5));
            int _8306 = int(((_8491.x | (_8491.y << 8u)) | (_8491.z << 16u)) | (_8491.w << 24u));
            if (_8306 == 0)
            {
                int _8311 = _1126 + 1;
                int2 _8505 = int2(_73.get_width(), _73.get_height());
                int _8506 = _8505.x;
                _10564 = float4(uint4((_73.read(uint2(int2(spvSMod(_8311, _8506), _8311 / _8506)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            int _8316 = _1126 + 1;
            int2 _8562 = int2(_73.get_width(), _73.get_height());
            int _8563 = _8562.x;
            uint4 _8577 = uint4((_73.read(uint2(int2(spvSMod(_8316, _8563), _8316 / _8563)), 0) * 255.0) + float4(0.5));
            int _8528 = _1126 + 2;
            int2 _8609 = int2(_73.get_width(), _73.get_height());
            int _8610 = _8609.x;
            uint4 _8624 = uint4((_73.read(uint2(int2(spvSMod(_8528, _8610), _8528 / _8610)), 0) * 255.0) + float4(0.5));
            float2 _8318 = in.m_292 - float2(as_type<float>(((_8577.x | (_8577.y << 8u)) | (_8577.z << 16u)) | (_8577.w << 24u)), as_type<float>(((_8624.x | (_8624.y << 8u)) | (_8624.z << 16u)) | (_8624.w << 24u)));
            int _8320 = _1126 + 3;
            int2 _8666 = int2(_73.get_width(), _73.get_height());
            int _8667 = _8666.x;
            uint4 _8681 = uint4((_73.read(uint2(int2(spvSMod(_8320, _8667), _8320 / _8667)), 0) * 255.0) + float4(0.5));
            float _8640 = as_type<float>(((_8681.x | (_8681.y << 8u)) | (_8681.z << 16u)) | (_8681.w << 24u));
            int _8632 = _1126 + 4;
            int2 _8713 = int2(_73.get_width(), _73.get_height());
            int _8714 = _8713.x;
            uint4 _8728 = uint4((_73.read(uint2(int2(spvSMod(_8632, _8714), _8632 / _8714)), 0) * 255.0) + float4(0.5));
            float _10553;
            if (_8306 == 1)
            {
                _10553 = dot(_8318, float2(_8640, as_type<float>(((_8728.x | (_8728.y << 8u)) | (_8728.z << 16u)) | (_8728.w << 24u))));
            }
            else
            {
                float _10554;
                if (_8306 == 2)
                {
                    _10554 = length(_8318) * _8640;
                }
                else
                {
                    _10554 = fract(((precise::atan2(_8318.y, _8318.x) * 0.15915493667125701904296875) + 0.5) - _8640);
                }
                _10553 = _10554;
            }
            int _8352 = _1126 + 5;
            int2 _8754 = int2(_73.get_width(), _73.get_height());
            int _8755 = _8754.x;
            uint4 _8769 = uint4((_73.read(uint2(int2(spvSMod(_8352, _8755), _8352 / _8755)), 0) * 255.0) + float4(0.5));
            int _8354 = int(((_8769.x | (_8769.y << 8u)) | (_8769.z << 16u)) | (_8769.w << 24u));
            float _10555;
            if (_8354 == 1)
            {
                _10555 = fract(_10553);
            }
            else
            {
                _10555 = _10553;
            }
            float _10556;
            if (_8354 == 2)
            {
                _10556 = 1.0 - abs(mod(_10555, 2.0) - 1.0);
            }
            else
            {
                _10556 = _10555;
            }
            int _8371 = _1126 + 6;
            int2 _8795 = int2(_73.get_width(), _73.get_height());
            int _8796 = _8795.x;
            uint4 _8810 = uint4((_73.read(uint2(int2(spvSMod(_8371, _8796), _8371 / _8796)), 0) * 255.0) + float4(0.5));
            int _8373 = int(((_8810.x | (_8810.y << 8u)) | (_8810.z << 16u)) | (_8810.w << 24u));
            int _8375 = _1126 + 7;
            if (_8373 == 0)
            {
                _10564 = float4(0.0);
                break;
            }
            if ((_8373 == 1) || (_10556 <= 0.0))
            {
                int _8387 = _1126 + 8;
                int2 _8824 = int2(_73.get_width(), _73.get_height());
                int _8825 = _8824.x;
                _10564 = float4(uint4((_73.read(uint2(int2(spvSMod(_8387, _8825), _8387 / _8825)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            if (_10556 >= 1.0)
            {
                int _8397 = (_8375 + (2 * _8373)) - 1;
                int2 _8853 = int2(_73.get_width(), _73.get_height());
                int _8854 = _8853.x;
                _10564 = float4(uint4((_73.read(uint2(int2(spvSMod(_8397, _8854), _8397 / _8854)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125);
                break;
            }
            int _10559;
            _10559 = _8375;
            int _10557 = 1;
            for (;;)
            {
                bool _8405 = _10557 < (_8373 - 1);
                bool _8413;
                if (_8405)
                {
                    int _8409 = _10559 + 2;
                    int2 _8900 = int2(_73.get_width(), _73.get_height());
                    int _8901 = _8900.x;
                    uint4 _8915 = uint4((_73.read(uint2(int2(spvSMod(_8409, _8901), _8409 / _8901)), 0) * 255.0) + float4(0.5));
                    _8413 = _10556 > as_type<float>(((_8915.x | (_8915.y << 8u)) | (_8915.z << 16u)) | (_8915.w << 24u));
                }
                else
                {
                    _8413 = _8405;
                }
                if (_8413)
                {
                    _10559 += 2;
                    _10557++;
                    continue;
                }
                else
                {
                    break;
                }
            }
            int2 _8947 = int2(_73.get_width(), _73.get_height());
            int _8948 = _8947.x;
            uint4 _8962 = uint4((_73.read(uint2(int2(spvSMod(_10559, _8948), _10559 / _8948)), 0) * 255.0) + float4(0.5));
            float _8921 = as_type<float>(((_8962.x | (_8962.y << 8u)) | (_8962.z << 16u)) | (_8962.w << 24u));
            int _8424 = _10559 + 2;
            int2 _8994 = int2(_73.get_width(), _73.get_height());
            int _8995 = _8994.x;
            uint4 _9009 = uint4((_73.read(uint2(int2(spvSMod(_8424, _8995), _8424 / _8995)), 0) * 255.0) + float4(0.5));
            float _8968 = as_type<float>(((_9009.x | (_9009.y << 8u)) | (_9009.z << 16u)) | (_9009.w << 24u));
            int _8427 = _10559 + 1;
            int2 _9023 = int2(_73.get_width(), _73.get_height());
            int _9024 = _9023.x;
            int _8430 = _10559 + 3;
            int2 _9052 = int2(_73.get_width(), _73.get_height());
            int _9053 = _9052.x;
            float _10562;
            if (_8968 > _8921)
            {
                _10562 = fast::clamp((_10556 - _8921) / (_8968 - _8921), 0.0, 1.0);
            }
            else
            {
                _10562 = 0.0;
            }
            _10564 = mix(float4(uint4((_73.read(uint2(int2(spvSMod(_8427, _9024), _8427 / _9024)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(uint4((_73.read(uint2(int2(spvSMod(_8430, _9053), _8430 / _9053)), 0) * 255.0) + float4(0.5))) * float4(0.0039215688593685626983642578125), float4(_10562));
            break;
        } while(false);
        bool _1130 = _874 == 4;
        float4 _10565;
        if (_1130 || (_874 == 5))
        {
            int2 _9123 = int2(_73.get_width(), _73.get_height());
            int _9124 = _9123.x;
            uint4 _9138 = uint4((_73.read(uint2(int2(spvSMod(_969, _9124), _969 / _9124)), 0) * 255.0) + float4(0.5));
            int _9089 = in.m_463 + 11;
            int2 _9170 = int2(_73.get_width(), _73.get_height());
            int _9171 = _9170.x;
            uint4 _9185 = uint4((_73.read(uint2(int2(spvSMod(_9089, _9171), _9089 / _9171)), 0) * 255.0) + float4(0.5));
            int _9075 = in.m_463 + 12;
            int2 _9227 = int2(_73.get_width(), _73.get_height());
            int _9228 = _9227.x;
            uint4 _9242 = uint4((_73.read(uint2(int2(spvSMod(_9075, _9228), _9075 / _9228)), 0) * 255.0) + float4(0.5));
            int _9193 = in.m_463 + 13;
            int2 _9274 = int2(_73.get_width(), _73.get_height());
            int _9275 = _9274.x;
            uint4 _9289 = uint4((_73.read(uint2(int2(spvSMod(_9193, _9275), _9193 / _9275)), 0) * 255.0) + float4(0.5));
            float4 _9081 = float4(as_type<float>(((_9138.x | (_9138.y << 8u)) | (_9138.z << 16u)) | (_9138.w << 24u)), as_type<float>(((_9185.x | (_9185.y << 8u)) | (_9185.z << 16u)) | (_9185.w << 24u)), as_type<float>(((_9242.x | (_9242.y << 8u)) | (_9242.z << 16u)) | (_9242.w << 24u)), as_type<float>(((_9289.x | (_9289.y << 8u)) | (_9289.z << 16u)) | (_9289.w << 24u)));
            int _1142 = in.m_463 + 14;
            int2 _9345 = int2(_73.get_width(), _73.get_height());
            int _9346 = _9345.x;
            uint4 _9360 = uint4((_73.read(uint2(int2(spvSMod(_1142, _9346), _1142 / _9346)), 0) * 255.0) + float4(0.5));
            int _9311 = in.m_463 + 15;
            int2 _9392 = int2(_73.get_width(), _73.get_height());
            int _9393 = _9392.x;
            uint4 _9407 = uint4((_73.read(uint2(int2(spvSMod(_9311, _9393), _9311 / _9393)), 0) * 255.0) + float4(0.5));
            int _9297 = in.m_463 + 16;
            int2 _9449 = int2(_73.get_width(), _73.get_height());
            int _9450 = _9449.x;
            uint4 _9464 = uint4((_73.read(uint2(int2(spvSMod(_9297, _9450), _9297 / _9450)), 0) * 255.0) + float4(0.5));
            int _9415 = in.m_463 + 17;
            int2 _9496 = int2(_73.get_width(), _73.get_height());
            int _9497 = _9496.x;
            uint4 _9511 = uint4((_73.read(uint2(int2(spvSMod(_9415, _9497), _9415 / _9497)), 0) * 255.0) + float4(0.5));
            float4 _9303 = float4(as_type<float>(((_9360.x | (_9360.y << 8u)) | (_9360.z << 16u)) | (_9360.w << 24u)), as_type<float>(((_9407.x | (_9407.y << 8u)) | (_9407.z << 16u)) | (_9407.w << 24u)), as_type<float>(((_9464.x | (_9464.y << 8u)) | (_9464.z << 16u)) | (_9464.w << 24u)), as_type<float>(((_9511.x | (_9511.y << 8u)) | (_9511.z << 16u)) | (_9511.w << 24u)));
            int _1147 = in.m_463 + 4;
            int2 _9574 = int2(_73.get_width(), _73.get_height());
            int _9575 = _9574.x;
            uint4 _9589 = uint4((_73.read(uint2(int2(spvSMod(_1147, _9575), _1147 / _9575)), 0) * 255.0) + float4(0.5));
            int _9540 = in.m_463 + 5;
            int2 _9621 = int2(_73.get_width(), _73.get_height());
            int _9622 = _9621.x;
            uint4 _9636 = uint4((_73.read(uint2(int2(spvSMod(_9540, _9622), _9540 / _9622)), 0) * 255.0) + float4(0.5));
            int _9523 = in.m_463 + 6;
            int2 _9678 = int2(_73.get_width(), _73.get_height());
            int _9679 = _9678.x;
            uint4 _9693 = uint4((_73.read(uint2(int2(spvSMod(_9523, _9679), _9523 / _9679)), 0) * 255.0) + float4(0.5));
            int _9644 = in.m_463 + 7;
            int2 _9725 = int2(_73.get_width(), _73.get_height());
            int _9726 = _9725.x;
            uint4 _9740 = uint4((_73.read(uint2(int2(spvSMod(_9644, _9726), _9644 / _9726)), 0) * 255.0) + float4(0.5));
            int _9530 = in.m_463 + 8;
            int2 _9782 = int2(_73.get_width(), _73.get_height());
            int _9783 = _9782.x;
            uint4 _9797 = uint4((_73.read(uint2(int2(spvSMod(_9530, _9783), _9530 / _9783)), 0) * 255.0) + float4(0.5));
            int _9748 = in.m_463 + 9;
            int2 _9829 = int2(_73.get_width(), _73.get_height());
            int _9830 = _9829.x;
            uint4 _9844 = uint4((_73.read(uint2(int2(spvSMod(_9748, _9830), _9748 / _9830)), 0) * 255.0) + float4(0.5));
            float2 _1154 = (((float2(as_type<float>(((_9589.x | (_9589.y << 8u)) | (_9589.z << 16u)) | (_9589.w << 24u)), as_type<float>(((_9636.x | (_9636.y << 8u)) | (_9636.z << 16u)) | (_9636.w << 24u))) * in.m_292.x) + (float2(as_type<float>(((_9693.x | (_9693.y << 8u)) | (_9693.z << 16u)) | (_9693.w << 24u)), as_type<float>(((_9740.x | (_9740.y << 8u)) | (_9740.z << 16u)) | (_9740.w << 24u))) * in.m_292.y)) + float2(as_type<float>(((_9797.x | (_9797.y << 8u)) | (_9797.z << 16u)) | (_9797.w << 24u)), as_type<float>(((_9844.x | (_9844.y << 8u)) | (_9844.z << 16u)) | (_9844.w << 24u)))) - _9081.xy;
            float4 _1170 = _1162.sample(_1162Smplr, mix(_9303.xy, _9303.zw, _1154 / (_9081.zw - _9081.xy)));
            float4 _10566;
            if (_1130)
            {
                _10566 = _10564 * _1170;
            }
            else
            {
                float4 _10545 = _10564;
                _10545.w = _10564.w * _1170.w;
                _10566 = _10545;
            }
            _10565 = _10566;
        }
        else
        {
            _10565 = _10564;
        }
        int _1190 = in.m_463 + 3;
        int2 _9876 = int2(_73.get_width(), _73.get_height());
        int _9877 = _9876.x;
        uint4 _9891 = uint4((_73.read(uint2(int2(spvSMod(_1190, _9877), _1190 / _9877)), 0) * 255.0) + float4(0.5));
        out.m_963 = float4(_10565.xyz, (_10565.w * as_type<float>(((_9891.x | (_9891.y << 8u)) | (_9891.z << 16u)) | (_9891.w << 24u))) * _10552);
        break;
    } while(false);
    return out;
}

