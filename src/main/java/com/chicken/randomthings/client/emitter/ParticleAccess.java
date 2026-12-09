package com.chicken.randomthings.client.emitter;

public interface ParticleAccess
{

    float emitter$getRed();

    float emitter$getBlue();

    ManagedParticle emitter$getState();

    void emitter$setState(ManagedParticle state);

    double emitter$getx();

    void emitter$setx(double value);

    double emitter$gety();

    void emitter$sety(double value);

    double emitter$getz();

    void emitter$setz(double value);

    double emitter$getxo();

    void emitter$setxo(double value);

    double emitter$getyo();

    void emitter$setyo(double value);

    double emitter$getzo();

    void emitter$setzo(double value);

    double emitter$getxd();

    void emitter$setxd(double value);

    double emitter$getyd();

    void emitter$setyd(double value);

    double emitter$getzd();

    void emitter$setzd(double value);

    float emitter$getgravity();

    void emitter$setgravity(float value);

    float emitter$getfriction();

    void emitter$setfriction(float value);

    float emitter$getalpha();

    void emitter$setalpha(float value);

    boolean emitter$gethasPhysics();

    void emitter$sethasPhysics(boolean value);

    boolean emitter$getstoppedByCollision();

    void emitter$setstoppedByCollision(boolean value);
}
