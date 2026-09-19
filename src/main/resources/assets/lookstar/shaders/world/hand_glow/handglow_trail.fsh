#version 150

layout(std140) uniform u_resolution
{
    vec2 resolution;
};

layout(std140) uniform u_intensity
{
    float intensity;
};

layout(std140) uniform u_flame
{
    vec4 flame;
};


uniform sampler2D u_texture;
uniform sampler2D u_previous;


out vec4 fragColor;



/////////////////////////////////////////////////////

float hash(vec2 p)
{
    p =
    fract(
        p *
        vec2(
        123.4,
        345.6
        )
    );

    p +=
    dot(
        p,
        p+34.5
    );

    return fract(
        p.x*p.y
    );
}



float noise(vec2 p)
{
    vec2 i=floor(p);
    vec2 f=fract(p);


    f =
    f*f*
    (3.0-2.0*f);



    float a=hash(i);
    float b=hash(i+vec2(1,0));
    float c=hash(i+vec2(0,1));
    float d=hash(i+vec2(1,1));


    return mix(
        mix(a,b,f.x),
        mix(c,d,f.x),
        f.y
    );
}



float fbm(vec2 p)
{
    float v=0.0;
    float a=0.5;


    for(int i=0;i<6;i++)
    {
        v += noise(p)*a;

        p *= 2.0;

        a *= 0.5;
    }


    return v;
}



/////////////////////////////////////////////////////


void main()
{

    vec2 uv =
    gl_FragCoord.xy /
    resolution;



    float time =
    flame.x;


    /////////////////////////////////////////////////////
    // smoke expansion
    /////////////////////////////////////////////////////


    float expand =
    0.001+
    sin(time*3.0)*0.0003;


    uv +=
    (uv-0.5)
    *
    expand;



    /////////////////////////////////////////////////////
    // wind distortion
    /////////////////////////////////////////////////////


    vec2 wind;


    wind.x =
    fbm(
        uv*4.0+
        vec2(
        time*0.12,
        time*0.08
        )
    )
    -
    0.5;



    wind.y =
    fbm(
        uv*5.0+
        vec2(
        -time*0.18,
        time*0.22
        )
    )
    -
    0.5;



    // extra small turbulence

    wind +=
    (
    fbm(
        uv*18.0+
        time
    )
    -
    0.5
    )
    *
    0.08;




    /////////////////////////////////////////////////////
    // current frame
    /////////////////////////////////////////////////////


    vec4 current =
    texture(
        u_texture,
        uv
    );




    /////////////////////////////////////////////////////
    // previous smoke feedback
    /////////////////////////////////////////////////////


    vec4 old =
    texture(
        u_previous,
        uv+
        wind*
        0.008
    );



    float density =
    old.a;



    /////////////////////////////////////////////////////
    // erosion
    /////////////////////////////////////////////////////


    float erosion =
    fbm(
        uv*24.0+
        vec2(
        time*0.15,
        -time*0.25
        )
    );



    density *=0.94;


    density -=
    erosion*
    0.015;



    density =
    clamp(
        density,
        0.0,
        1.0
    );



    /////////////////////////////////////////////////////
    // soften old smoke
    /////////////////////////////////////////////////////


    old.rgb *= density;

    old.a =
    density;



    /////////////////////////////////////////////////////
    // combine
    /////////////////////////////////////////////////////


    vec4 result;



    result.rgb =
    current.rgb +
    old.rgb;



    result.a =
    max(
        current.a,
        density
    );



    /////////////////////////////////////////////////////
    // nonlinear density
    /////////////////////////////////////////////////////


    result.a =
    pow(
        result.a,
        0.92
    );



    result.a *=
    intensity;



    fragColor =
    result;

}