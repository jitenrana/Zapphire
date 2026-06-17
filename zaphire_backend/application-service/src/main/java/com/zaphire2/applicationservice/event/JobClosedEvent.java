package com.zaphire2.applicationservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class JobClosedEvent implements Serializable {
    private Long jobId;
    private String jobTitle;
    private String companyName;
}
