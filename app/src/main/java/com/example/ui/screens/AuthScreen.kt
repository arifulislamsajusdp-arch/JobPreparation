package com.example.ui.screens

import com.example.data.sync.ValidatedReleaseUpdate

internal fun isLoginBlockedByUpdate(validatedRelease: ValidatedReleaseUpdate?): Boolean =
    validatedRelease != null
