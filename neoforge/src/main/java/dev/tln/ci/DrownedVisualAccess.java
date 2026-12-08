package dev.tln.ci;

/** Render state belongs to the tracked entity and is neither saved nor copied on conversion. */
public interface DrownedVisualAccess {
    NativeProfessionVisuals.State tln$professionVisual();
    void tln$setProfessionVisual(NativeProfessionVisuals.State state);
}
