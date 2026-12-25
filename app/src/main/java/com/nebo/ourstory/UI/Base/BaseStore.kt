package com.nebo.ourstory.UI.Base

import androidx.lifecycle.ViewModel
import com.nebo.ourstory.App.AppStoreProtocol

abstract class BaseStore(protected val appStore: AppStoreProtocol) : ViewModel()
