package org.example.vinany.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.example.vinany.models.ModelesClassificationFacebook;
import org.example.vinany.models.dto.ModelesClassificationFacebookSearch;
import org.springframework.web.bind.annotation.*;
import org.example.vinany.services.ModelesPage;
import org.example.vinany.services.interfaces.ModelesClassificationFacebookService;
import org.example.vinany.utils.WebUtils;
import org.springframework.data.domain.Page;
import org.springframework.validation.BindingResult;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.HashMap;

import org.example.vinany.dto.PageActive;
import org.example.vinany.dto.RenommageModeleRequest;
import org.example.vinany.dto.RestResponse;
import org.example.vinany.dto.VersionModele;
import org.example.vinany.exception.CompteException;
import org.example.vinany.exception.ResourceNotFoundException;
import java.util.List;

@RestController
@RequestMapping("/modelesclassificationfacebooks")
@Tag(name = "Modeles classification facebook", description = "Modeles classification facebook Management APIs")
public class ModelesClassificationFacebookController {
	private final ModelesClassificationFacebookService modelesclassificationfacebookService;

	private final ModelesPage modelesPage;

	public ModelesClassificationFacebookController(ModelesClassificationFacebookService modelesclassificationfacebookService,
	                                               ModelesPage modelesPage) {
	   this.modelesPage = modelesPage;
	   this.modelesclassificationfacebookService = modelesclassificationfacebookService;
	}

	@Operation(
	    summary = "Retrieve all modeles classification facebook",
	    description = "Get a paginated and sorted list of modeles classification facebook items. Returns an empty list if no data is found."
	)
	@ApiResponses({
	    @ApiResponse(
	        responseCode = "200",
	        description = "Successfully retrieved the paginated list of modeles classification facebook",
	        content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiResponse.class))
	    ),
	    @ApiResponse(
	        responseCode = "204",
	        description = "No modeles classification facebook found"
	    )
	})
	@GetMapping
	public ResponseEntity<RestResponse<Page<ModelesClassificationFacebook>>> getAllModelesClassificationFacebooks(
	    @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive pageActive,
	    @Parameter(description = "Page number (0-indexed)", example = "0")
	    @RequestParam(defaultValue = "0") int page,
	
	    @Parameter(description = "Size of the page", example = "10")
	    @RequestParam(defaultValue = "10") int size,
	
	    @Parameter(
	        description = "Sorting criteria in the format: property,(asc|desc). "
	                + "Multiple sort criteria can be passed using semicolon separator. "
	                + "Example: id,asc;name,desc",
	        example = "id,asc"
	    )
	    @RequestParam(defaultValue = "id,asc") String sortParam) {
	
	    Sort sortObj = WebUtils.createSortObject(sortParam);
	    Pageable pageable = PageRequest.of(page, size, sortObj);
	    Page<ModelesClassificationFacebook> modelesclassificationfacebooks = modelesclassificationfacebookService.getAllModelesClassificationFacebook(pageActive.id(), pageable);
	
	    String message = "modeles classification facebook retrieved successfully";
	
	    if(!modelesclassificationfacebooks.hasContent()) {
	            message = "No modeles classification facebook found";
	            throw new ResourceNotFoundException(message);
	    }
	
	    RestResponse<Page<ModelesClassificationFacebook>> response = RestResponse.buildSuccessResponse(
	            HttpStatus.OK,
	            message,
	            modelesclassificationfacebooks
	    );
	    return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@Operation(
	    summary = "Retrieve all modeles classification facebook",
	    description = "Get a paginated and sorted list of modeles classification facebook items. Returns an empty list if no data is found."
	)
	@ApiResponses({
	    @ApiResponse(
	        responseCode = "200",
	        description = "Successfully retrieved the paginated list of modeles classification facebook",
	        content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiResponse.class))
	    ),
	    @ApiResponse(
	        responseCode = "204",
	        description = "No modeles classification facebook found"
	    )
	})
	@PostMapping("/search")
	public ResponseEntity<RestResponse<Page<ModelesClassificationFacebook>>> getAllModelesClassificationFacebooks(
	    @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive pageActive,
	    @Parameter(description = "Page number (0-indexed)", example = "0")
	    @RequestParam(defaultValue = "0") int page,
	
	    @Parameter(description = "Size of the page", example = "10")
	    @RequestParam(defaultValue = "10") int size,
	
	    @Parameter(
	        description = "Sorting criteria in the format: property,(asc|desc). "
	                + "Multiple sort criteria can be passed using semicolon separator. "
	                + "Example: id,asc;name,desc",
	        example = "id,asc"
	    )
	    @RequestParam(defaultValue = "id,asc") String sortParam,
	    @RequestBody ModelesClassificationFacebookSearch object) {
	
	    Sort sortObj = WebUtils.createSortObject(sortParam);
	    Pageable pageable = PageRequest.of(page, size, sortObj);
	    Page<ModelesClassificationFacebook> modelesclassificationfacebooks = modelesclassificationfacebookService.getAllModelesClassificationFacebook(pageActive.id(), pageable, object);
	
	    String message = "modeles classification facebook retrieved successfully";
	
	    if(!modelesclassificationfacebooks.hasContent()) {
	            message = "No modeles classification facebook found";
	            throw new ResourceNotFoundException(message);
	    }
	
	    RestResponse<Page<ModelesClassificationFacebook>> response = RestResponse.buildSuccessResponse(
	            HttpStatus.OK,
	            message,
	            modelesclassificationfacebooks
	    );
	    return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@Operation(
	    summary = "Lister les versions des modèles",
	    description = "Toutes les versions de la page, la plus récente en premier, sans leur contenu. "
	            + "La première version utilisable d'une cible est celle que la prédiction prend par défaut."
	)
	@ApiResponse(responseCode = "200", description = "Versions de la page, éventuellement aucune")
	@GetMapping("/versions")
	public ResponseEntity<List<VersionModele>> getVersions(
	    @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive pageActive) {
	    return ResponseEntity.ok(modelesPage.versions(pageActive.id()));
	}

	@Operation(
	    summary = "Get modeles classification facebook by ID",
	    description = "Retrieve a specific modeles classification facebook item by its ID"
	)
	@ApiResponses({
	    @ApiResponse(
	        responseCode = "200",
	        description = "Successfully retrieved the modeles classification facebook",
	        content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiResponse.class))
	    ),
	    @ApiResponse(
	        responseCode = "404",
	        description = "Modeles classification facebook not found with the provided ID"
	    )
	})
	@GetMapping("/{id}")
	public ResponseEntity<RestResponse<ModelesClassificationFacebook>> getModelesClassificationFacebookById(
	    @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive pageActive,
	    @Parameter(description = "ID of the modeles classification facebook to retrieve", required = true)
	    @PathVariable Integer id
	) {
	    ModelesClassificationFacebook modelesclassificationfacebook = modelesclassificationfacebookService.getModelesClassificationFacebookById(pageActive.id(), id);
	    RestResponse<ModelesClassificationFacebook> response = RestResponse.buildSuccessResponse(HttpStatus.OK,
	            "modeles classification facebook retrieved successfully", modelesclassificationfacebook);
	    return ResponseEntity.ok(response);
	}

	@Operation(
	     summary = "Export Modeles classification facebook to CSV",
	     description = "Generate a CSV file from a provided list of Modeles classification facebook objects."
	)
	@ApiResponses({
	   @ApiResponse(
	   responseCode = "200",
	   description = "CSV file successfully generated",
	   content = @Content(mediaType = "text/csv")
	   ),
	   @ApiResponse(
	   responseCode = "400",
	   description = "Invalid or empty list provided"
	   )
	})
	@PostMapping(value = "/export/csv", consumes = "application/json", produces = "text/csv")
	public ResponseEntity<byte[]> exportModelesClassificationFacebookToCsv(
	    @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive pageActive,
	    @RequestBody List<ModelesClassificationFacebook> modelesclassificationfacebook) {
	  
	  String csvContent = modelesclassificationfacebookService.exportModelesClassificationFacebookToCSV(pageActive.id(), modelesclassificationfacebook);
	  
	  return ResponseEntity.ok()
	   .header("Content-Disposition", "attachment; filename=ModelesClassificationFacebook.csv")
	   .contentType(org.springframework.http.MediaType.TEXT_PLAIN)
	   .body(csvContent.getBytes(java.nio.charset.StandardCharsets.UTF_8));
	}

	@Operation(
	    summary = "Route retirée",
	    description = "Un modèle vient toujours d'un entraînement : POST /entrainement/lancer."
	)
	@ApiResponse(responseCode = "410", description = "Route retirée")
	@PostMapping
	public ResponseEntity<?> createModelesClassificationFacebook() {
	    throw new CompteException(HttpStatus.GONE, "ROUTE_RETIREE",
	            "Un modèle ne s'ajoute plus à la main. Lancez un entraînement.");
	}

	@Operation(
	    summary = "Rename a modeles classification facebook",
	    description = "Only the name changes. The other values come from the training."
	)
	@ApiResponses({
	    @ApiResponse(
	        responseCode = "200",
	        description = "Modeles classification facebook updated successfully",
	        content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiResponse.class))
	    ),
	    @ApiResponse(
	        responseCode = "404",
	        description = "Modeles classification facebook not found with the provided ID"
	    ),
	    @ApiResponse(
	        responseCode = "400",
	        description = "Invalid modeles classification facebook supplied"
	    )
	})
	@PutMapping("/{id}")
	public ResponseEntity<?> updateModelesClassificationFacebook(
	    @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive pageActive,
	    @Parameter(description = "ID of the modeles classification facebook to update", required = true)
	    @PathVariable Integer id,
	    @Parameter(description = "Updated modeles classification facebook object", required = true)
	    @RequestBody @Valid RenommageModeleRequest demande,
	    BindingResult bindingResult
	) {
	    if (bindingResult.hasErrors()) {
	       HashMap<String, String> errors = new HashMap<>();
	       bindingResult.getFieldErrors().forEach(error -> {
	           errors.put(error.getField(), error.getDefaultMessage());
	       });
	       RestResponse<HashMap<String, String>> errorResponse =
	       RestResponse.buildErrorResponse(HttpStatus.BAD_REQUEST,
	       "Validation failed", errors);
	
	       return ResponseEntity.badRequest().body(errorResponse);
	    }
	    ModelesClassificationFacebook updateModelesClassificationFacebook = modelesclassificationfacebookService.renommer(pageActive.id(), id, demande.nomModele());
	    RestResponse<ModelesClassificationFacebook> response = RestResponse.buildSuccessResponse(HttpStatus.OK,
	            "modeles classification facebook updated successfully", updateModelesClassificationFacebook);
	    return ResponseEntity.ok(response);
	}

	@Operation(
	    summary = "Delete modeles classification facebook",
	    description = "Delete a modeles classification facebook item by its ID. Returns success even if modeles classification facebook was already deleted."
	)
	@ApiResponses({
	    @ApiResponse(
	        responseCode = "200",
	        description = "Modeles classification facebook deleted successfully or already deleted"
	    )
	})
	@DeleteMapping("/{id}")
	public ResponseEntity<RestResponse<Void>> deleteModelesClassificationFacebookById(
	    @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive pageActive,
	    @Parameter(description = "ID of the modeles classification facebook to delete", required = true)
	    @PathVariable Integer id
	) {
		try {
			modelesclassificationfacebookService.getModelesClassificationFacebookById(pageActive.id(), id);
			modelesclassificationfacebookService.deleteModelesClassificationFacebook(pageActive.id(), id);
			return ResponseEntity.ok(
				RestResponse.buildSuccessResponse(
					HttpStatus.OK,
					"modeles classification facebook deleted successfully",
					null
				)
			);
		} catch (ResourceNotFoundException ex) {
			return ResponseEntity.ok(
				RestResponse.buildSuccessResponse(
					HttpStatus.OK,
					"modeles classification facebook already deleted or does not exist",
					null
				)
			);
		}
	}
}

