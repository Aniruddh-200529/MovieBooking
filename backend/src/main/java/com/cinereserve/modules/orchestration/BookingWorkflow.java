package com.cinereserve.modules.orchestration;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name="booking_workflows",uniqueConstraints=@UniqueConstraint(name="uk_workflow_booking",columnNames="bookingReference"))
public class BookingWorkflow {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,length=36) private String workflowReference=UUID.randomUUID().toString();
    @Column(nullable=false,length=36) private String bookingReference;
    @Column(nullable=false,length=190) private String userEmail;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private WorkflowStatus status=WorkflowStatus.STARTED;
    @Column(nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
    @Column(nullable=false) private LocalDateTime updatedAt=LocalDateTime.now();
    @Column(length=500) private String lastError;
    protected BookingWorkflow() {}
    public BookingWorkflow(String bookingReference,String userEmail){this.bookingReference=bookingReference;this.userEmail=userEmail;this.createdAt=LocalDateTime.now();this.updatedAt=createdAt;}
    public Long getId(){return id;} public String getWorkflowReference(){return workflowReference;} public String getBookingReference(){return bookingReference;} public String getUserEmail(){return userEmail;} public WorkflowStatus getStatus(){return status;} public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getUpdatedAt(){return updatedAt;} public String getLastError(){return lastError;}
    public void transition(WorkflowStatus status){this.status=status;this.updatedAt=LocalDateTime.now();this.lastError=null;}
    public void fail(String message,WorkflowStatus status){this.status=status;this.updatedAt=LocalDateTime.now();this.lastError=message==null?"Workflow could not complete.":message.substring(0,Math.min(500,message.length()));}
}
