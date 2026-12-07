package com.acasia.calls;
interface IPrivilegedBridge {
    void destroy() = 16777114;
    int launchCallPanel(String episode) = 1;
    int grantCallPermissions() = 2;
}
