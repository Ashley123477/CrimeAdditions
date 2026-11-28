package com.ashley.crimeadditions.compat.trash;

/** Implemented on Nifty's existing entity; no additional entity type or ticker. */
public interface TrashCleanup {
    long crimeadditions$cleanupAt();
    void crimeadditions$runCleanup();
}
