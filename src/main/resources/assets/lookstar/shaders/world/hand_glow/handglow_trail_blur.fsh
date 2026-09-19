#version 150

layout(std140) uniform u_resolution
{
    vec2 resolution;
};

layout(std140) uniform u_radius
{
    float radius;
};


uniform sampler2D u_texture;


out vec4 fragColor;



const int SAMPLES = 6;



float gaussian(float x,float sigma)
{
    return exp(
        -(x*x) /
        (2.0*sigma*sigma)
    );
}



void main()
{

    vec2 uv =
    gl_FragCoord.xy /
    resolution;



    vec4 color =
    vec4(0.0);


    float weightSum = 0.0;



    float sigma =
    float(SAMPLES)*0.3;



    // вертикальный blur для дыма

    vec2 stepUv =
    vec2(
    0.0,
    max(radius,1.0)
    )
    /
    resolution;



    for(int i=-SAMPLES;i<=SAMPLES;i++)
    {

        float w =
        gaussian(
            float(i),
            sigma
        );


        color +=
        texture(
            u_texture,
            uv + stepUv*float(i)
        )
        *
        w;


        weightSum += w;

    }



    fragColor =
    color /
    weightSum;
}