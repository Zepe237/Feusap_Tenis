package feusap.example.tenis.service;

import feusap.example.tenis.ApplicationStatus;
import feusap.example.tenis.HealthCheck;
import feusap.example.tenis.repository.HealthCheckRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class HealthCheckService {
    @Autowired
    private HealthCheckRepository healthCheckRepository;
    public HealthCheck healthCheck(){
        Long applicationConnections = healthCheckRepository.countApplicationConnections();
        if(applicationConnections>0){
            return new HealthCheck(ApplicationStatus.OK, "Welcome to Feusap Tenis");
        }
        else {
            return new HealthCheck(ApplicationStatus.KO, "Feusap Tenis is not fully functional please check your configurations");
        }
    }
    public String home(){
        return "API Tenis is running 🚀";
    }
}
