package com.cinereserve.modules.show;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController @RequestMapping("/api/shows")
public class ShowController {
    private final ShowService service; private final ShowCancellationService cancellations; public ShowController(ShowService service,ShowCancellationService cancellations){this.service=service;this.cancellations=cancellations;}
    @GetMapping public List<MovieShow> browse(@RequestParam(required=false) Long movieId,@RequestParam(required=false) Long theatreId){return service.browse(movieId,theatreId);}
    @GetMapping("/admin") @PreAuthorize("hasRole('ADMIN')") public List<MovieShow> adminList(){return service.adminList();}
    @GetMapping("/{id}") public MovieShow get(@PathVariable Long id){return service.get(id);}
    @PostMapping @PreAuthorize("hasRole('ADMIN')") public MovieShow create(@Valid @RequestBody ShowRequest request){return service.create(request);}
    @PutMapping("/{id}") @PreAuthorize("hasRole('ADMIN')") public MovieShow update(@PathVariable Long id,@Valid @RequestBody ShowRequest request){return service.update(id,request);}
    @PostMapping("/{id}/cancel") @PreAuthorize("hasRole('ADMIN')") public ShowCancellationView cancel(@PathVariable Long id,@Valid @RequestBody(required=false) ShowCancellationRequest request){return cancellations.cancel(id,request==null?null:request.reason());}
}
