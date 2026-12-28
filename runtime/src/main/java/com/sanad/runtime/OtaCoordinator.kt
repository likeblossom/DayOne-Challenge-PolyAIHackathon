package com.sanad.runtime

import kotlinx.coroutines.sync.Mutex

object OtaCoordinator { val mutex = Mutex() }
