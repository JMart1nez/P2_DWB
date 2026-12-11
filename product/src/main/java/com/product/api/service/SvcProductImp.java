package com.product.api.service;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.product.api.dto.in.DtoProductIn;
import com.product.api.dto.out.DtoProductListOut;
import com.product.api.dto.out.DtoProductOut;
import com.product.api.entity.Product;
import com.product.api.entity.ProductImage;
import com.product.api.repository.RepoProduct;
import com.product.api.repository.RepoProductImage;
import com.product.common.mapper.MapperProduct;
import com.product.exception.ApiException;

@Service
public class SvcProductImp implements SvcProduct {

    @Autowired
    RepoProduct repo;

    @Autowired
    RepoProductImage repoImage;

    @Autowired
    MapperProduct mapper;

    @Override
    public ResponseEntity<List<DtoProductListOut>> getProducts() {
        try {
            List<Product> products = repo.findAll();
            return new ResponseEntity<>(mapper.fromProductList(products), HttpStatus.OK);
        } catch (DataAccessException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Error de base de datos");
        }
    }

	@Override
    public ResponseEntity<DtoProductOut> getProduct(Integer id) {
	    try {
		    validateProductId(id);
		    DtoProductOut product = repo.getProductDetail(id);
		    if (product == null) {
			    throw new ApiException(HttpStatus.NOT_FOUND, "El id del producto no existe");
		    }

		    List<ProductImage> productImages = repoImage.findByProductId(id);
		    List<String> images = new ArrayList<>();
		    for (ProductImage img : productImages) {
			    if (img.getImage() != null && !img.getImage().isEmpty()) {
			    	images.add(img.getImage());
			    }
		    }
		    product.setImages(images);

		    return new ResponseEntity<>(product, HttpStatus.OK);
	    } catch (DataAccessException e) {
		    throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Error de base de datos");
	    }
    }

    @Override
    public ResponseEntity<String> createProduct(DtoProductIn in) {
        try {
            Product product = mapper.fromDto(in);
            product = repo.save(product);

            ProductImage productImage = new ProductImage();
            productImage.setProductId(product.getProduct_id());
            productImage.setImage("");
            productImage.setStatus(1);
            repoImage.save(productImage);

            return new ResponseEntity<>("El producto ha sido registrado", HttpStatus.CREATED);
        } catch (DataAccessException e) {
            if (e.getLocalizedMessage().contains("ux_product_gtin"))
                throw new ApiException(HttpStatus.CONFLICT, "El gtin del producto ya está registrado");
            if (e.getLocalizedMessage().contains("ux_product_product"))
                throw new ApiException(HttpStatus.CONFLICT, "El nombre del producto ya está registrado");
            if (e.getLocalizedMessage().contains("fk_product_category"))
                throw new ApiException(HttpStatus.NOT_FOUND, "El id de categoría no existe");

            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Error de base de datos");
        }
    }

    @Override
    public ResponseEntity<String> updateProduct(Integer id, DtoProductIn in) {
        try {
            validateProductId(id);
            Product product = mapper.fromDto(id, in);
            repo.save(product);
            return new ResponseEntity<>("El producto ha sido actualizado", HttpStatus.OK);
        } catch (DataAccessException e) {
            if (e.getLocalizedMessage().contains("ux_product_gtin"))
                throw new ApiException(HttpStatus.CONFLICT, "El gtin del producto ya está registrado");
            if (e.getLocalizedMessage().contains("ux_product_product"))
                throw new ApiException(HttpStatus.CONFLICT, "El nombre del producto ya está registrado");
            if (e.getLocalizedMessage().contains("fk_product_category"))
                throw new ApiException(HttpStatus.NOT_FOUND, "El id de categoría no existe");

            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Error de base de datos");
        }
    }

    @Override
    public ResponseEntity<String> enableProduct(Integer id) {
        try {
            validateProductId(id);
            Product product = repo.findById(id).get();
            product.setStatus(1);
            repo.save(product);
            return new ResponseEntity<>("El producto ha sido activado", HttpStatus.OK);
        } catch (DataAccessException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Error de base de datos");
        }
    }

    @Override
    public ResponseEntity<String> disableProduct(Integer id) {
        try {
            validateProductId(id);
            Product product = repo.findById(id).get();
            product.setStatus(0);
            repo.save(product);
            return new ResponseEntity<>("El producto ha sido desactivado", HttpStatus.OK);
        } catch (DataAccessException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Error de base de datos");
        }
    }

    private void validateProductId(Integer id) {
        try {
            if (repo.findById(id).isEmpty()) {
                throw new ApiException(HttpStatus.NOT_FOUND, "El id del producto no existe");
            }
        } catch (DataAccessException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Error de base de datos");
        }
    }
}