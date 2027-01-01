package com.aerstrap.mobile;

interface IUserService {
    void destroy() = 16777114;
    void exit() = 1;
    String ping() = 2;
    String writeClientAppSettings(String json) = 3;
    String readClientAppSettings() = 4;
}
