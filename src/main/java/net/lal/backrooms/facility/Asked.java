package net.lal.backrooms.facility;

/** On every entity (AppearMixin): whether somebody asked for it to be where it is, or it was saved there. */
public interface Asked {
    void backrooms$ask();
    boolean backrooms$asked();
}
